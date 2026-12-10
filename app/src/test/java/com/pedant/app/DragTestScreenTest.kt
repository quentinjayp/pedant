package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The drag test's page, mid-drag, drawn to build/outputs/roborazzi/drag-test (with -Proborazzi.test.record=true). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class DragTestScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun midDrag() {
        val vm = AppViewModel(RuntimeEnvironment.getApplication())
        compose.setContent {
            PedantTheme { Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { DragTestScreen(vm) } }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/drag-test/01-before.png")
        val from = compose.onNodeWithText("faire").fetchSemanticsNode().boundsInRoot.center
        val to = compose.onNodeWithText("ça").fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { down(from) }
        for (k in 1..12) {
            compose.onRoot().performTouchInput { moveTo(from + (to - from) * (k / 12f) + Offset(0f, 1f)) }
            compose.waitForIdle()
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/drag-test/02-mid-drag.png")
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/drag-test/03-after.png")
    }
}
