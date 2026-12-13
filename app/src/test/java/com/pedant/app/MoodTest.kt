package com.pedant.app

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Gemma's mood in a scenario, and stage directions taken out of its replies. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MoodTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun load() {
        loadLanguages(context)
        Instructions.load(context)
        Scenario.load(context)
    }

    private val french get() = LANGUAGES.first { it.code == "fr" }
    private val english get() = LANGUAGES.first { it.code == "en" }
    private val roleScenario get() = Scenario.forBand(Band.Basic).first { it.role != null }

    @Test
    fun noMoodInNoScenario() {
        repeat(20) { assertNull(Instructions.drawMood(Scenario.None, Random(it))) }
    }

    @Test
    fun aListedMoodInAScenario() {
        assertTrue(Instructions.moods.isNotEmpty())
        repeat(20) { assertTrue(Instructions.drawMood(roleScenario, Random(it)) in Instructions.moods) }
    }

    @Test
    fun theSameSeedDrawsTheSameMood() {
        assertEquals(Instructions.drawMood(roleScenario, Random(7)), Instructions.drawMood(roleScenario, Random(7)))
    }

    @Test
    fun theMoodEndsTheInstructions() {
        val mood = Instructions.moods.first()
        val withMood = Instructions.system(french, roleScenario, english, Band.Basic, mood)
        val without = Instructions.system(french, roleScenario, english, Band.Basic)
        assertFalse(without.contains("Your mood:"))
        assertTrue(withMood.startsWith(without))
        assertTrue(withMood.endsWith("\n" + Instructions.mood(mood)))
        assertTrue(Instructions.mood(mood)!!.startsWith("Your mood: "))
    }

    @Test
    fun aMoodNoLongerListedIsLeftOut() {
        assertNull(Instructions.mood("no-such-mood"))
        assertEquals(
            Instructions.system(french, roleScenario, english, Band.Basic),
            Instructions.system(french, roleScenario, english, Band.Basic, "no-such-mood"),
        )
    }

    @Test
    fun moodLabels() {
        assertEquals("Very sarcastic", Instructions.moodLabel("very-sarcastic"))
        assertEquals("Excited", Instructions.moodLabel("excited"))
        assertNull(Instructions.moodLabel("no-such-mood"))
    }

    @Test
    fun aSavedConversationKeepsItsMood() {
        val dir = folder.newFolder()
        SavedConversation("fr", roleScenario, Register.Casual, emptyList(), emptyList(), null, emptyList(), 0, null, mood = "gloomy").save(dir)
        assertEquals("gloomy", SavedConversation.load(dir)?.mood)
        SavedConversation("fr", Scenario.None, Register.Casual, emptyList(), emptyList(), null, emptyList(), 0, null).save(dir)
        assertNull(SavedConversation.load(dir)?.mood)
    }

    @Test
    fun stageDirectionsAreTakenOut() {
        fun reply(raw: String) = Tutor.parse("REPLY: $raw").reply
        assertEquals("Vous dites ?", reply("(Soupir théâtral, un geste vers le ciel) Vous dites ?"))
        assertEquals("C'est bon, mais... Tu veux autre chose ?", reply("C'est bon, mais... (soupir) Tu veux autre chose ?"))
        assertEquals("Voilà. C'était parfait, non ?", reply("Voilà. [Il regarde par la fenêtre] C'était parfait, non ?"))
        assertEquals("Le poulet, d'accord.", reply("Le poulet, d'accord. (Il grimace)"))
        assertEquals("Bonsoir !", reply("Bonsoir ! (Je soupire en m'appuy"))
        assertEquals("Un café ?", reply("Un café ?"))
    }
}
