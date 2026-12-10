package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A lesson's line is added as in a conversation: the chat scrolls to it, and the lines already there
 * stay on screen. (They used to vanish and fade back in, the whole chat at once, after each line.)
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class LessonLineTest {

    @get:Rule
    val compose = createComposeRule()

    /** The share of dark (text) pixels in the middle of the screen, where the chat is, of a frame captured now. */
    private fun textShown(name: String): Double {
        val file = File("build/outputs/roborazzi/lesson-line/$name.png")
        // Roborazzi only writes the image when recording.
        System.setProperty("roborazzi.test.record", "true")
        compose.onRoot().captureRoboImage(file.path)
        val image = checkNotNull(BitmapFactory.decodeFile(file.path))
        var dark = 0
        var all = 0
        for (y in image.height / 6 until image.height * 5 / 6 step 4) for (x in 0 until image.width step 4) {
            val c = image.getPixel(x, y)
            val light = (Color.red(c) + Color.green(c) + Color.blue(c)) / 3
            all++
            if (light < 120) dark++
        }
        return dark.toDouble() / all
    }

    @Test
    fun theChatStaysOnScreenAsALineIsAdded() {
        val app = RuntimeEnvironment.getApplication()
        val vm = AppViewModel(app)
        val french = LANGUAGES.first { it.code == "fr" }
        val lesson = checkNotNull(Lessons.find("hello"))
        val steps = LessonMaker.steps(lesson, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en"))
        val earlier = (1..8).map { LessonLine.Tutor("An earlier line of the chat, number $it, long enough to take two lines on the screen.") }
        vm.showLessonForTest(AppViewModel.LessonRun(french, lesson, steps, 0), earlier + LessonLine.Start("Hello"))
        compose.setContent {
            PedantTheme { Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { vm.lessonRun?.let { LessonScreen(vm, it) } } }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        for (n in 1..2) {
            // The tutor's "…", then the line in its place.
            compose.runOnUiThread { vm.tellLessonForTest(null) }
            repeat(30) { compose.mainClock.advanceTimeByFrame() }
            val before = textShown("line$n-before")
            compose.runOnUiThread { vm.tellLessonForTest(LessonLine.Tutor("A new line of the tutor's, number $n, long enough to take two lines.")) }
            for (frame in 0 until 12) {
                compose.mainClock.advanceTimeByFrame()
                val shown = textShown("line$n-$frame")
                assertTrue("line $n, frame $frame: text on screen fell from $before to $shown", shown > before / 2)
            }
        }
    }
}
