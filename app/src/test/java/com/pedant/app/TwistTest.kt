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

/** What goes wrong in a conversation at Independent: drawn by the app, given to Gemma in its role. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TwistTest {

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

    @Test
    fun everyIndependentScenarioHasTwists() {
        Scenario.forBand(Band.Independent).forEach { assertTrue(it.id, it.twists.isNotEmpty()) }
    }

    @Test
    fun noTwistBelowIndependentOrInNoScenario() {
        val both = Scenario.forBand(Band.Basic).first { Band.Independent in it.bands }
        repeat(20) {
            assertNull(both.drawTwist(Band.Basic, Random(it)))
            assertNull(Scenario.None.drawTwist(Band.Independent, Random(it)))
        }
    }

    @Test
    fun aTwistOrNoneAtIndependent() {
        val scenario = Scenario.byId("hire-car")
        val drawn = (0 until 200).map { scenario.drawTwist(Band.Independent, Random(it)) }.toSet()
        assertEquals(scenario.twists.toSet() + setOf(null), drawn)
    }

    @Test
    fun theTwistIsPartOfTheRole() {
        val scenario = Scenario.byId("hire-car")
        val twist = scenario.twists.first()
        val with = Instructions.system(french, scenario, english, Band.Independent, twist = twist)
        val without = Instructions.system(french, scenario, english, Band.Independent)
        assertFalse(without.contains(twist))
        assertTrue(with.contains("Role-play: ${scenario.role} Something goes wrong in this conversation: $twist"))
    }

    @Test
    fun aSavedConversationKeepsItsTwist() {
        val dir = folder.newFolder()
        val scenario = Scenario.byId("hire-car")
        val twist = scenario.twists.first()
        SavedConversation("fr", scenario, Register.Formal, emptyList(), emptyList(), null, emptyList(), 0, null, band = Band.Independent, twist = twist).save(dir)
        assertEquals(twist, SavedConversation.load(dir)?.twist)
    }
}
