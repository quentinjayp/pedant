package com.pedant.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The most recent conversation, saved whenever the app is idle so it can be continued later,
 * exactly where it was left. Only one is kept: starting a new conversation replaces it.
 */
data class SavedConversation(
    val languageCode: String,
    val scenario: Scenario,
    val register: Register,
    val chat: List<ChatItem>,
    /** What was said to and by Gemma, so it can pick up the conversation. */
    val history: List<Tutor.Turn>,
    /** The phrase being practised and its expected sounds, if any. */
    val drillPhrase: String?,
    val drillWords: List<RefWord>,
    val drillAttempts: Int,
    val editableIndex: Int?,
    /** Beginner's word-by-word step under way: the word reached, and the failed tries at it. */
    val walkPosition: Int? = null,
    val walkFails: Int = 0,
    /** Repeat word's phrase waiting for Start learning (see AppViewModel.walkPending). */
    val walkPending: Boolean = false,
    /** Whether the tip that what was said can be edited has been shown and gone (see AppViewModel.editTipShown). */
    val editTipDone: Boolean = false,
    /** The learner's own language in this conversation; English for one saved before it could be chosen. */
    val ownCode: String = DEFAULT_OWN,
    /** The quiz on this conversation, if one was started and left part way. */
    val quiz: Quiz? = null,
    /**
     * How many phrases had been said when the quiz was last offered and taken or skipped: it's
     * offered again only once more have been said.
     */
    val quizOfferedAt: Int = 0,
    /** The conversation's band; Basic for one saved before the bands. */
    val band: Band = Band.Basic,
    /** Gemma's mood in it (see [Instructions.moods]); none in No Scenario or for one saved before the moods. */
    val mood: String? = null,
    /** What goes wrong in it, as Gemma is told (see [Scenario.drawTwist]); none below Independent, in No Scenario, or for one saved before the twists. */
    val twist: String? = null,
) {
    companion object {
        fun file(dir: File) = File(dir, "conversation.json")

        /** Bumped when the saved format changes; a conversation saved in another format is discarded. */
        private const val VERSION = 4

        fun load(dir: File): SavedConversation? {
            val file = file(dir)
            if (!file.exists()) return null
            val saved = runCatching {
                JSONObject(file.readText()).takeIf { it.optInt("version") == VERSION }?.let(::fromJson)
            }.getOrNull()
            if (saved == null) file.delete()
            return saved
        }

        private fun fromJson(o: JSONObject) = SavedConversation(
            languageCode = o.getString("language"),
            scenario = Scenario.byId(o.getString("scenario")),
            register = Register.valueOf(o.getString("register")),
            band = o.optString("band").let { b -> Band.entries.firstOrNull { it.name == b } } ?: Band.Basic,
            chat = o.getJSONArray("chat").objects().map(::chatItem),
            history = o.getJSONArray("history").objects().map { Tutor.Turn(it.getBoolean("learner"), it.getString("text")) },
            drillPhrase = o.optStringOrNull("drillPhrase"),
            drillWords = o.optJSONArray("drillWords")?.objects()?.map {
                RefWord(it.getString("word"), it.getJSONArray("sounds").strings(), it.getJSONArray("shown").strings())
            }.orEmpty(),
            drillAttempts = o.optInt("drillAttempts"),
            editableIndex = if (o.has("editableIndex")) o.getInt("editableIndex") else null,
            walkPosition = if (o.has("walkPosition")) o.getInt("walkPosition") else null,
            walkFails = o.optInt("walkFails"),
            walkPending = o.optBoolean("walkPending"),
            editTipDone = o.optBoolean("editTipDone"),
            ownCode = o.optString("own", DEFAULT_OWN),
            quiz = o.optJSONObject("quiz")?.let { q -> runCatching { Quiz.fromJson(q) }.getOrNull() },
            quizOfferedAt = o.optInt("quizOfferedAt"),
            mood = o.optStringOrNull("mood"),
            twist = o.optStringOrNull("twist"),
        )

        private fun chatItem(o: JSONObject): ChatItem = when (o.getString("type")) {
            "user" -> ChatItem.User(o.getString("text"))
            "spoken" -> ChatItem.Spoken(o.getString("text"), o.optBoolean("typed"))
            "tutor" -> ChatItem.Tutor(o.getString("reply"), o.optStringOrNull("english"))
            "say" -> ChatItem.Say(o.getString("english"), o.getString("phrase"))
            "attempt" -> attemptFromJson(o)
            else -> ChatItem.Note(o.getString("text"))
        }

        /** A try, as [attemptJson] writes it (a lesson's chat keeps its tries the same way). */
        internal fun attemptFromJson(o: JSONObject) = ChatItem.Attempt(
            o.getString("heard"), o.getString("sounds"), attemptResult(o.getJSONObject("result")), o.getString("phrase"),
        )

        internal fun attemptJson(item: ChatItem.Attempt): JSONObject = JSONObject().put("type", "attempt")
            .put("heard", item.heard).put("sounds", item.sounds).put("result", json(item.result)).put("phrase", item.phrase)

        private fun json(r: AttemptResult) = JSONObject()
            .put("wordScore", r.wordScore)
            .put("soundScore", r.soundScore)
            .put("passed", r.passed)
            .put("words", JSONArray(r.words.map {
                JSONObject().put("word", it.word).put("expected", JSONArray(it.expected)).put("reference", JSONArray(it.reference))
                    .put("heard", it.heard)
                    .put("score", it.score).put("heardWord", it.heardWord).put("passed", it.passed)
            }))

        private fun attemptResult(o: JSONObject) = AttemptResult(
            wordScore = o.getDouble("wordScore"),
            soundScore = o.getDouble("soundScore"),
            passed = o.getBoolean("passed"),
            words = o.getJSONArray("words").objects().map {
                WordResult(
                    word = it.getString("word"),
                    expected = it.getJSONArray("expected").strings(),
                    reference = it.getJSONArray("reference").strings(),
                    heard = it.getString("heard"),
                    score = it.getDouble("score"),
                    heardWord = it.optStringOrNull("heardWord"),
                    passed = it.getBoolean("passed"),
                )
            },
        )
    }

    /** Writes this conversation, replacing the saved one; a crash midway leaves the old one intact. */
    fun save(dir: File) {
        val o = JSONObject()
            .put("version", VERSION)
            .put("language", languageCode)
            .put("scenario", scenario.id)
            .put("mood", mood)
            .put("twist", twist)
            .put("register", register.name)
            .put("band", band.name)
            .put("chat", JSONArray(chat.map { json(it) }))
            .put("history", JSONArray(history.map { JSONObject().put("learner", it.fromLearner).put("text", it.text) }))
            .put("drillPhrase", drillPhrase)
            .put("drillWords", JSONArray(drillWords.map {
                JSONObject().put("word", it.word).put("sounds", JSONArray(it.sounds)).put("shown", JSONArray(it.shown))
            }))
            .put("drillAttempts", drillAttempts)
            .put("editableIndex", editableIndex)
            .put("walkPosition", walkPosition)
            .put("walkFails", walkFails)
            .put("walkPending", walkPending)
            .put("editTipDone", editTipDone)
            .put("own", ownCode)
            .put("quiz", quiz?.toJson())
            .put("quizOfferedAt", quizOfferedAt)
        val tmp = File(dir, "conversation.json.tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(file(dir))
    }

    private fun json(item: ChatItem): JSONObject = when (item) {
        is ChatItem.User -> JSONObject().put("type", "user").put("text", item.text)
        is ChatItem.Spoken -> JSONObject().put("type", "spoken").put("text", item.text).put("typed", item.typed)
        is ChatItem.Tutor -> JSONObject().put("type", "tutor").put("reply", item.reply)
            .put("english", item.english)
        is ChatItem.Say -> JSONObject().put("type", "say").put("english", item.english).put("phrase", item.phrase)
        is ChatItem.Attempt -> attemptJson(item)
        is ChatItem.Note -> JSONObject().put("type", "note").put("text", item.text)
    }
}
