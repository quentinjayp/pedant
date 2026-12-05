package com.pedant.app

import android.content.Context
import android.os.Build
import android.os.CancellationSignal
import android.os.ProfilingResult
import android.os.Trace
import android.system.Os
import android.system.OsConstants
import androidx.annotation.RequiresApi
import androidx.core.os.BufferFillPolicy
import androidx.core.os.SystemTraceRequestBuilder
import androidx.core.os.requestProfiling
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pedant's steps as named blocks in a profile (a system trace, read with Perfetto) recorded from
 * Settings with [ProfileRecorder]. Blocks may start on one thread and end on another, as a
 * coroutine's work does. When nothing is recording they cost next to nothing.
 */
object Profile {
    private val cookies = AtomicInteger()

    /** Runs [block] as the block [name]. */
    inline fun <T> section(name: String, block: () -> T): T {
        val cookie = begin(name)
        try {
            return block()
        } finally {
            end(name, cookie)
        }
    }

    /** Starts the block [name]; [end] it with the number returned. Also notes the app's memory. */
    fun begin(name: String): Int {
        val cookie = cookies.incrementAndGet()
        runCatching {
            if (!Trace.isEnabled()) return cookie
            Trace.beginAsyncSection(name, cookie)
            Trace.setCounter("Pedant memory (MB)", residentBytes() / 1_000_000)
        }
        return cookie
    }

    fun end(name: String, cookie: Int) {
        runCatching { if (Trace.isEnabled()) Trace.endAsyncSection(name, cookie) }
    }
}

/** Memory the app is using right now (resident set size), in bytes; 0 if it can't be read. */
internal fun residentBytes(): Long = runCatching {
    File("/proc/self/statm").readText().trim().split(' ')[1].toLong() * Os.sysconf(OsConstants._SC_PAGESIZE)
}.getOrDefault(0L)

/**
 * Records a profile: Android's system trace of the app (every thread, the processor and memory,
 * and the [Profile] blocks), for one or two turns. Android decides how often an app may record,
 * and may refuse. Needs Android 15.
 */
@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
class ProfileRecorder(private val context: Context) {
    private var stopping: CancellationSignal? = null

    /**
     * Starts recording, for at most [MAX_MS]. [onDone] gets the profile, copied where it can be
     * shared, or why there's none.
     */
    fun start(onDone: (profile: File?, problem: String?) -> Unit) {
        val signal = CancellationSignal()
        stopping = signal
        val request = SystemTraceRequestBuilder()
            .setDurationMs(MAX_MS)
            // A long recording keeps its latest part.
            .setBufferFillPolicy(BufferFillPolicy.RING_BUFFER)
            .setBufferSizeKb(BUFFER_KB)
            .setCancellationSignal(signal)
            .setTag("pedant")
            .build()
        requestProfiling(context, request, context.mainExecutor) { result ->
            stopping = null
            val path = result.resultFilePath
            if (result.errorCode == ProfilingResult.ERROR_NONE && path != null) {
                val shared = File(context.cacheDir, "profiles").apply { mkdirs() }
                    .resolve("pedant-${System.currentTimeMillis() / 1000}.perfetto-trace")
                runCatching { File(path).copyTo(shared, overwrite = true) }
                    .onSuccess { onDone(it, null) }
                    .onFailure { onDone(null, "The profile couldn't be copied: ${it.message}") }
            } else {
                onDone(null, problem(result))
            }
        }
    }

    /** Stops recording; the profile follows. */
    fun stop() {
        stopping?.cancel()
    }

    private fun problem(result: ProfilingResult): String {
        val why = when (result.errorCode) {
            ProfilingResult.ERROR_FAILED_RATE_LIMIT_PROCESS, ProfilingResult.ERROR_FAILED_RATE_LIMIT_SYSTEM ->
                "Android allows only so many recordings: try again later."
            ProfilingResult.ERROR_FAILED_PROFILING_IN_PROGRESS -> "Something else is being recorded."
            ProfilingResult.ERROR_FAILED_NO_DISK_SPACE -> "The phone is short of space."
            else -> "It couldn't be recorded (error ${result.errorCode})."
        }
        return listOfNotNull(why, result.errorMessage?.takeIf { it.isNotBlank() }).joinToString(" ")
    }

    companion object {
        /** The longest recording: a few turns. */
        const val MAX_MS = 180_000

        private const val BUFFER_KB = 64 * 1024
    }
}
