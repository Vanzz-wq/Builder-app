package dev.builderapp

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.io.File
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-night-xhdpi")
class StudioTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun visible(text: String) {
        ui.waitUntil(15000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
        ui.onAllNodesWithText(text).onFirst().assertIsDisplayed()
    }

    private fun capture(name: String) {
        ui.waitForIdle()
        ui.runOnIdle {
            val root = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bitmap))
            val output = File("build/screens/$name.png")
            output.parentFile!!.mkdirs()
            output.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
    }

    @Test fun navigate() {
        visible("Skip")
        ui.onNodeWithText("Skip").performClick()
        visible("Recent projects")
        capture("home")
        ui.onNodeWithText("Projects").performClick()
        visible("No projects yet")
        ui.onNodeWithContentDescription("New project").performClick()
        ui.onAllNodesWithText("Pocket").onFirst().performClick()
        visible("Pocket")
        ui.onAllNodesWithText("Pocket").onFirst().performClick()
        visible("Manage")
        ui.onAllNodesWithText("Build").onFirst().performClick()
        visible("Configuration")
        capture("build")
        ui.onNodeWithText("Release APK").performClick()
        visible("Release unavailable")
        ui.onNodeWithText("Tools").performClick()
        visible("Local worker")
        capture("tools")
        ui.onNodeWithText("Settings").performClick()
        visible("Appearance")
        ui.onNodeWithText("Language").performClick()
        ui.onNodeWithText("Bahasa Indonesia").performClick()
        visible("Tampilan")
    }

    @Test @Config(sdk = [35], qualifiers = "w840dp-h1024dp-notnight-mdpi")
    fun tablet() {
        visible("Skip")
        ui.onNodeWithText("Skip").performClick()
        visible("Recent projects")
        ui.onNodeWithText("Settings").performClick()
        visible("Appearance")
        capture("tablet")
    }
}
