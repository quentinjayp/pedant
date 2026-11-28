package com.pedant.app

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Records what the app was doing so a crash can be explained on the next launch.
 * Native crashes (in the model libraries) can't be caught, so before each risky step the app
 * writes down the step; if the process dies, the step is still recorded when it starts again.
 */
class Diagnostics(private val context: Context) {

    private val prefs = context.getSharedPreferences("diagnostics", Context.MODE_PRIVATE)

    /**
     * Whether debug mode is on (Settings, off by default). Only then is anything recorded: the
     * steps, the event log and crashes, and a crash reported when the app opens next. Off, nothing
     * is written, so nothing slows the app down. Turned on, recording starts afresh: nothing from
     * before (a step, a crash, Android's record of how the app closed) is reported.
     */
    var enabled: Boolean
        get() = debugMode(context)
        set(on) {
            if (on == enabled) return
            debug = on
            context.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putBoolean(DEBUG_MODE, on).apply()
            if (on) {
                prefs.edit().remove("step").apply()
                writer.execute { runCatching { markSeen(recentExits()); eventLog.delete(); javaCrashFile.delete() } }
            }
        }
    private val javaCrashFile = File(context.filesDir, "last-crash.txt")

    /** Catches Kotlin/Java crashes and, in debug mode, saves their stack trace before the app closes. */
    fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            if (enabled) runCatching {
                val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
                javaCrashFile.writeText("Thread: ${thread.name}\n$trace")
            }
            previous?.uncaughtException(thread, error)
        }
    }

    private val eventLog = File(context.filesDir, "events.log")

    /**
     * Adds a timestamped line to a short rolling log that is included in crash reports, with the
     * memory in use at that moment, so a report shows what grew before the phone ran short.
     * Written on a thread of its own, since it's often called from the main thread and reading the
     * memory and writing the file can be slow when the phone is short of memory.
     */
    fun log(event: String) {
        if (!enabled) return
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        writer.execute {
            runCatching {
                eventLog.appendText("$time $event · ${appMemory()}, ${phoneMemory()}\n")
                // Trim now and then rather than rewriting the file on every event.
                if (eventLog.length() > 32_768) eventLog.writeText(eventLog.readLines().takeLast(60).joinToString("\n") + "\n")
            }
        }
    }

    /**
     * The app's memory right now: all of it, then the part that is its own (which Android can't
     * take back) and the part that is files (mostly the models' files, which Android can drop and
     * the app then has to read again).
     */
    private fun appMemory(): String = runCatching {
        val fields = File("/proc/self/statm").readText().trim().split(' ')
        val page = Os.sysconf(OsConstants._SC_PAGESIZE)
        val all = fields[1].toLong() * page / 1_000_000
        val files = fields[2].toLong() * page / 1_000_000
        "app $all MB (${all - files} its own, $files files)"
    }.getOrDefault("app memory unknown")

    /** The phone's free memory right now, and whether Android counts it as low. */
    private fun phoneMemory(): String {
        val am = context.getSystemService(ActivityManager::class.java) ?: return "phone memory unknown"
        val info = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return "phone free ${info.availMem / 1_000_000} of ${info.totalMem / 1_000_000} MB" +
            if (info.lowMemory) ", LOW" else ""
    }

    /** The step in progress, saved synchronously so it survives a native crash. */
    var step: String?
        get() = prefs.getString("step", null)
        set(value) {
            if (!enabled || value == prefs.getString("step", null)) return
            prefs.edit().putString("step", value).commit()
            value?.let { log(it) }
        }

    /**
     * A description of the last crash if the previous run ended in one, else null.
     * Reading it marks it as seen.
     */
    fun takeCrashReport(): String? {
        if (!enabled) return null
        val unfinishedStep = step
        val javaTrace = javaCrashFile.takeIf { it.exists() }?.readText()
        val exits = recentExits()
        // Android also closes background apps for memory; only report if something went wrong.
        val crashed = exits.any {
            it.reason in setOf(
                ApplicationExitInfo.REASON_CRASH,
                ApplicationExitInfo.REASON_CRASH_NATIVE,
                ApplicationExitInfo.REASON_ANR,
            )
        }
        if (unfinishedStep == null && javaTrace == null && !crashed) {
            markSeen(exits)
            return null
        }

        val report = buildString {
            appendLine("App version: ${appVersion()}")
            unfinishedStep?.let { appendLine("Was doing: $it") }
            exits.forEachIndexed { i, exit ->
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(exit.timestamp))
                appendLine()
                appendLine(if (i == 0) "Last closed at: $time" else "Before that, closed at: $time")
                appendLine("Reason: ${reasonName(exit.reason)}")
                exit.description?.let { d -> appendLine("Details: $d") }
                appendLine("Memory used: ${exit.pss / 1024} MB (resident ${exit.rss / 1024} MB)")
            }
            if (eventLog.exists()) {
                appendLine()
                appendLine("Recent events:")
                eventLog.readLines().takeLast(25).forEach { appendLine(it) }
            }
            javaTrace?.let { appendLine(); append(it.take(4000)) }
        }

        step = null
        javaCrashFile.delete()
        markSeen(exits)
        return report
    }

    private fun appVersion(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "unknown"

    private fun markSeen(exits: List<ApplicationExitInfo>) {
        exits.firstOrNull()?.let { prefs.edit().putLong("lastExitSeen", it.timestamp).commit() }
    }

    /** How the app closed recently (newest first), since the last report. */
    private fun recentExits(): List<ApplicationExitInfo> {
        val am = context.getSystemService(ActivityManager::class.java) ?: return emptyList()
        val seen = prefs.getLong("lastExitSeen", 0)
        return am.getHistoricalProcessExitReasons(context.packageName, 0, 3).filter { it.timestamp > seen }
    }

    private fun reasonName(reason: Int) = when (reason) {
        ApplicationExitInfo.REASON_CRASH -> "app error (Java/Kotlin crash)"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash (inside a model library)"
        ApplicationExitInfo.REASON_ANR -> "app stopped responding"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "out of memory (closed by Android)"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "used too many resources"
        ApplicationExitInfo.REASON_SIGNALED -> "killed by a signal"
        ApplicationExitInfo.REASON_EXIT_SELF -> "the app (or a library inside it) exited by itself"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "closed by the user (swiped away or force stopped)"
        ApplicationExitInfo.REASON_USER_STOPPED -> "stopped by the user"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "a system service it depended on stopped"
        ApplicationExitInfo.REASON_FREEZER -> "frozen and closed by the system"
        ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "app was updated"
        ApplicationExitInfo.REASON_OTHER -> "closed by the system (other)"
        else -> "code $reason"
    }

    private companion object {
        /** Writes the event log's lines in order, one at a time, off the caller's thread. */
        val writer: ExecutorService = Executors.newSingleThreadExecutor { Thread(it, "diagnostics").apply { isDaemon = true } }

        /** Debug mode's setting, in the "ui" preferences with the app's other choices. */
        const val DEBUG_MODE = "debugMode"

        /** Debug mode, read once and then kept, since it's asked before every step. */
        @Volatile var debug: Boolean? = null

        fun debugMode(context: Context): Boolean =
            debug ?: context.getSharedPreferences("ui", Context.MODE_PRIVATE).getBoolean(DEBUG_MODE, false).also { debug = it }
    }
}
