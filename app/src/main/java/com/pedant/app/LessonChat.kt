package com.pedant.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** A line of a lesson's chat: the tutor's, a personal phrase's card, a tip, a phrase taught, or the learner's reply. */
sealed interface LessonLine {
    /** Where a lesson starts in its topic's chat. */
    data class Start(val title: String) : LessonLine

    /** The tutor's line; [play] is something it says that can be heard again (▶). */
    data class Tutor(val text: String, val play: String? = null) : LessonLine

    /**
     * A personal phrase's card ("Make it yours"): [ask], what to say about themselves, and [how], in
     * which language. The phrase's model ("I'm from the country of …") isn't shown on it.
     */
    data class Yours(val ask: String, val how: String) : LessonLine {
        companion object {
            /** The card's [how]: a whole sentence in [own], translated into [language] (English names). */
            fun how(own: String, language: String) = "Say it as a whole sentence in $own, and we'll translate it into $language."
        }
    }

    /** A tip card: more about how something works. */
    data class Tip(val text: String) : LessonLine

    /** A phrase taught: its forms (both of a gendered phrase), each one's IPA, and its register. */
    data class Phrase(val forms: List<String>, val ipa: List<String?>, val register: Register?) : LessonLine

    /** The learner's reply: an answer picked, or what was heard when it wasn't graded. */
    data class Said(val text: String) : LessonLine

    /** A graded try at saying a phrase. */
    data class Tried(val attempt: ChatItem.Attempt) : LessonLine

    /** What the lesson taught: each phrase's forms and meaning, to hear again. */
    data class Learned(val phrases: List<Pair<List<String>, String>>) : LessonLine
}

/**
 * A topic's chat in one language: its lessons' lines, one after another. [stepStart] is where the
 * page left on ([lessonId], [position]) starts, so a lesson continued later goes back over that page.
 */
data class LessonChat(val lines: List<LessonLine>, val lessonId: String?, val position: Int, val stepStart: Int) {

    fun save(file: File) {
        file.parentFile?.mkdirs()
        val o = JSONObject()
            .put("lines", JSONArray(lines.map(::json)))
            .put("lessonId", lessonId)
            .put("position", position)
            .put("stepStart", stepStart)
        val tmp = File(file.path + ".tmp")
        tmp.writeText(o.toString())
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    companion object {
        /** [code]'s chat for [topicId]. */
        fun file(dir: File, code: String, topicId: String) = File(dir, "$code-$topicId.json")

        fun load(file: File): LessonChat? = runCatching {
            if (!file.exists()) return null
            val o = JSONObject(file.readText())
            val lines = o.getJSONArray("lines").objects().mapNotNull(::line)
            LessonChat(lines, o.optStringOrNull("lessonId"), o.optInt("position"), o.optInt("stepStart"))
        }.getOrNull()

        /** A saved line, or null for a type this build doesn't know (from a later build), which is left out. */
        private fun line(o: JSONObject): LessonLine? = when (o.getString("type")) {
            "start" -> LessonLine.Start(o.getString("title"))
            "tip" -> LessonLine.Tip(o.getString("text"))
            "yours" -> LessonLine.Yours(o.getString("ask"), o.getString("how"))
            "phrase" -> LessonLine.Phrase(
                o.getJSONArray("forms").strings(),
                o.getJSONArray("ipa").let { a -> (0 until a.length()).map { if (a.isNull(it)) null else a.getString(it) } },
                Register.entries.firstOrNull { it.name == o.optStringOrNull("register") },
            )
            "said" -> LessonLine.Said(o.getString("text"))
            "tried" -> LessonLine.Tried(SavedConversation.attemptFromJson(o.getJSONObject("attempt")))
            "learned" -> LessonLine.Learned(
                o.getJSONArray("phrases").objects().map { it.getJSONArray("forms").strings() to it.getString("meaning") },
            )
            "tutor" -> LessonLine.Tutor(o.getString("text"), o.optStringOrNull("play"))
            else -> o.optStringOrNull("text")?.let { LessonLine.Tutor(it) }
        }

        private fun json(line: LessonLine): JSONObject = when (line) {
            is LessonLine.Start -> JSONObject().put("type", "start").put("title", line.title)
            is LessonLine.Tutor -> JSONObject().put("type", "tutor").put("text", line.text).put("play", line.play)
            is LessonLine.Tip -> JSONObject().put("type", "tip").put("text", line.text)
            // With a text too, which a build without the card reads as a tutor line.
            is LessonLine.Yours -> JSONObject().put("type", "yours").put("ask", line.ask).put("how", line.how)
                .put("text", "${line.ask} ${line.how}")
            is LessonLine.Phrase -> JSONObject().put("type", "phrase").put("forms", JSONArray(line.forms))
                .put("ipa", JSONArray(line.ipa.map { it ?: JSONObject.NULL })).put("register", line.register?.name)
            is LessonLine.Said -> JSONObject().put("type", "said").put("text", line.text)
            is LessonLine.Tried -> JSONObject().put("type", "tried").put("attempt", SavedConversation.attemptJson(line.attempt))
            is LessonLine.Learned -> JSONObject().put("type", "learned").put(
                "phrases",
                JSONArray(line.phrases.map { (forms, meaning) -> JSONObject().put("forms", JSONArray(forms)).put("meaning", meaning) }),
            )
        }
    }
}
