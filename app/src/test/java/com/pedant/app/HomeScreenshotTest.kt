package com.pedant.app

import android.app.ActivityManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws the home page, the setup page and the page for a phone with too little memory to build/outputs/roborazzi/home (when run with -Proborazzi.test.record=true).
 * Not compared against anything: it's there to be looked at.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class HomeScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun home() {
        val vm = AppViewModel(RuntimeEnvironment.getApplication())
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { HomeScreen(vm) }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/home/01-home.png")
    }

    @Test
    fun setupChoosesTheLanguagesToDownload() {
        val vm = AppViewModel(RuntimeEnvironment.getApplication())
        assertEquals(Screen.Setup, vm.screen)
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { SetupScreen(vm) }
            }
        }
        compose.onNodeWithText("Download models").assertIsNotEnabled()
        compose.onNodeWithText("Choose a language").performClick()
        compose.onNodeWithText("Search").performTextInput("fren")
        compose.onNodeWithText("French").performClick()
        compose.onNodeWithText("Add a language").performClick()
        compose.onNodeWithText("Search").performTextInput("swed")
        compose.onNodeWithText("Swedish").performClick()
        compose.waitForIdle()
        assertEquals(listOf("fr", "sv"), vm.setupLanguages.map { it.code })
        compose.onNodeWithText("Download models").assertIsEnabled()
        captureScreenRoboImage("build/outputs/roborazzi/home/02-setup.png")
    }

    @Test
    fun phoneWithTooLittleMemoryGoesNoFurther() {
        val app = RuntimeEnvironment.getApplication()
        val info = ActivityManager.MemoryInfo().apply { totalMem = 5_600_000_000L }
        shadowOf(app.getSystemService(ActivityManager::class.java)).setMemoryInfo(info)
        val vm = AppViewModel(app)
        assertEquals(Screen.TooLittleMemory, vm.screen)
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { TooLittleMemoryScreen() }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/home/03-too-little-memory.png")
    }

    @Test
    fun phoneWithEightGigabytesRuns() {
        val app = RuntimeEnvironment.getApplication()
        // What an 8 GB phone reports: less than 8 GB, since the system keeps some.
        val info = ActivityManager.MemoryInfo().apply { totalMem = 7_400_000_000L }
        shadowOf(app.getSystemService(ActivityManager::class.java)).setMemoryInfo(info)
        assertEquals(Screen.Setup, AppViewModel(app).screen)
    }
}
