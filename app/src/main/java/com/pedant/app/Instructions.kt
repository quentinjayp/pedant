package com.pedant.app

import android.content.Context
import org.json.JSONObject
import kotlin.random.Random

/**
 * Gemma's instructions, from assets/instructions.json (also read by the evals, tools/evals.py).
 * Each takes the language being learned and the learner's own language ([own]).
 */
object Instructions {
    private lateinit var json: JSONObject

    fun load(context: Context) {
        if (!::json.isInitialized) {
            json = JSONObject(context.assets.open("instructions.json").bufferedReader().use { it.readText() })
        }
    }

    private fun text(name: String, language: Language, own: Language) = fill(json.getString(name), language, own)

    private fun fill(text: String, language: Language, own: Language) = text
        .replace("{language}", language.englishName)
        .replace("{anOwn}", own.withArticle)
        .replace("{own}", own.englishName)

    /** [text] with [band]'s parts in place of {band}, {reply}, {translation} and {translationGuide}. */
    private fun withBand(text: String, band: Band): String {
        val b = json.getJSONObject("bands").getJSONObject(band.name)
        return text.replace("{band}", b.getString("band")).replace("{reply}", b.getString("reply"))
            .replace("{translation}", b.getString("translation")).replace("{translationGuide}", b.getString("translationGuide"))
    }

    fun start(register: Register) = json.getString("start").replace("{register}", register.name.lowercase())

    fun said(phrase: String, register: Register) =
        json.getString("said").replace("{register}", register.name.lowercase()).replace("{phrase}", phrase)

    /** The moods Gemma can be given in a scenario, by name: see [mood]. */
    val moods: List<String> get() = json.getJSONObject("moods").keys().asSequence().toList()

    /** A mood for a new conversation in [scenario], drawn by [random]; none in No Scenario. */
    fun drawMood(scenario: Scenario, random: Random): String? = if (scenario.role == null) null else moods.randomOrNull(random)

    /** What Gemma is told of [mood] (one of [moods]); null for one no longer listed. */
    fun mood(mood: String): String? =
        json.getJSONObject("moods").optString(mood).takeIf { it.isNotEmpty() }?.let { json.getString("mood").replace("{mood}", it) }

    /** [mood] as shown to the learner ("very-sarcastic" as "Very sarcastic"); null for one no longer listed. */
    fun moodLabel(mood: String): String? =
        mood.takeIf { json.getJSONObject("moods").has(it) }?.replace('-', ' ')?.replaceFirstChar { it.uppercase() }

    /**
     * What Gemma is told for a conversation: the learning instructions at [band], then how to open
     * it (with its role, and the [twist] in that role, if it has one), then its [mood], if it has one.
     */
    fun system(language: Language, scenario: Scenario, own: Language, band: Band, mood: String? = null, twist: String? = null): String {
        val role = scenario.role?.let { r -> twist?.let { "$r " + json.getString("twist").replace("{twist}", it) } ?: r }
        val setting = scenario.setting(language)
        val opening = when {
            role == null -> text("openDefault", language, own)
            // A retired scenario has no settings: Gemma isn't told where.
            setting == null -> text("openRole", language, own).replace("Where: {setting}.\n", "").replace("{role}", role)
            else -> text("openRole", language, own).replace("{role}", role).replace("{setting}", setting)
        }
        return fill(withBand(json.getString("learning"), band), language, own) + "\n\n" + opening +
            mood?.let(::mood)?.let { "\n$it" }.orEmpty()
    }

    fun replyTranslate(language: Language, own: Language) = text("replyTranslate", language, own)

    /**
     * For Gemma correcting the speech recognizer's transcript ([heard]) of a recording of the learner
     * speaking [language] (see [Tutor.transcribe]); when [mixed] (Free talk), [language] with words of
     * their own language ([own]).
     */
    fun transcribe(language: Language, own: Language, heard: String, mixed: Boolean = false) =
        text(if (mixed) "transcribeMixed" else "transcribe", language, own) +
            json.getString("transcribeCorrect").replace("{heard}", heard)
    fun translate(language: Language, register: Register, own: Language, band: Band) =
        fill(withBand(json.getString("translate"), band), language, own).replace("{register}", register.name.lowercase())
    fun lookup(language: Language, own: Language) = text("lookup", language, own)
    fun sentenceLookup(language: Language, own: Language) = text("sentenceLookup", language, own)
    fun quizForms(language: Language, own: Language) = text("quizForms", language, own)
    fun quizAlike(language: Language, own: Language) = text("quizAlike", language, own)
    fun quizMeaningCheck(language: Language, own: Language) = text("quizMeaningCheck", language, own)
    fun lessonJudge(language: Language, own: Language) = text("lessonJudge", language, own)
    fun quizArticles(language: Language, own: Language) =
        text("quizArticles", language, own).replace("{articles}", articleTitle(language.articles).dropLast(1).lowercase())
}
