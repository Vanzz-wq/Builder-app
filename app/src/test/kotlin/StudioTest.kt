package dev.builderapp

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.geometry.Offset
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

    private fun exerciseDock() {
        val dock = ui.onNodeWithTag("dock")
        val record = System.getenv("BUILDER_CAPTURE") == "1"
        val times = mutableListOf<Long>()
        var frame = 0
        fun advance() {
            ui.mainClock.advanceTimeBy(48)
            if (record) {
                ui.waitForIdle()
                ui.runOnIdle {
                    val root = ui.activity.window.decorView
                    val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    val start = System.nanoTime()
                    root.draw(canvas)
                    times += System.nanoTime() - start
                    val output = File("build/gesture/${frame++.toString().padStart(3, '0')}.png")
                    output.parentFile!!.mkdirs()
                    output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bitmap.recycle()
                }
            }
        }
        ui.onNodeWithContentDescription("Home").assertIsSelected()
        ui.onNodeWithContentDescription("Tools").assertHasClickAction()
        ui.mainClock.autoAdvance = false
        try {
            repeat(4) { advance() }
            dock.performTouchInput { down(Offset(width * .19f, centerY)) }
            for (n in 1..16) {
                dock.performTouchInput { moveTo(Offset(width * (.19f + n * .039f), centerY), 48L) }
                advance()
            }
            dock.performTouchInput { up() }
            repeat(12) { advance() }
            ui.onNodeWithContentDescription("Tools").assertIsSelected()
            // Interrupt a spring in flight with a fresh touch and reverse direction.
            ui.onNodeWithContentDescription("Projects").performClick()
            repeat(2) { advance() }
            dock.performTouchInput { down(center) }
            for (n in 1..8) {
                dock.performTouchInput { moveBy(Offset(width * .035f, 0f), 48L) }
                advance()
            }
            dock.performTouchInput { up() }
            repeat(10) { advance() }
            ui.onNodeWithContentDescription("Home").performClick()
            repeat(12) { advance() }
        } finally {
            ui.mainClock.autoAdvance = true
        }
        if (record) File("build/gesture/times-ns.txt").writeText(times.joinToString("\n"))
        ui.onNodeWithContentDescription("Home").assertIsSelected()
    }

    @Test fun navigate() {
        visible("Skip")
        ui.onNodeWithText("Skip").performClick()
        visible("Recent projects")
        capture("home")
        exerciseDock()
        ui.onNodeWithContentDescription("Projects").performClick()
        visible("No projects yet")
        ui.onNodeWithContentDescription("New project").performClick()
        ui.onAllNodesWithText("Pocket").onFirst().performClick()
        visible("Pocket")
        ui.onAllNodesWithText("Pocket").onFirst().performClick()
        visible("Manage")
        ui.onNodeWithText("Files").performClick()
        visible("build.gradle")
        ui.onNodeWithContentDescription("Back").performClick()
        visible("Manage")
        ui.onAllNodesWithText("Build").onFirst().performClick()
        visible("Configuration")
        capture("build")
        ui.onNodeWithText("Release APK").performClick()
        visible("Release unavailable")
        ui.onNodeWithContentDescription("Tools").performClick()
        visible("Local worker")
        capture("tools")
        ui.onNodeWithContentDescription("Settings").performClick()
        visible("Appearance")
        ui.onNodeWithText("Language").performClick()
        ui.onNodeWithText("Bahasa Indonesia").performClick()
        visible("Tampilan")
    }

    @Test @Config(sdk = [35], qualifiers = "w840dp-h1024dp-notnight-mdpi")
    fun tablet() {
        Lens().effect(480f, 64f, .4f)
        visible("Skip")
        ui.onNodeWithText("Skip").performClick()
        visible("Recent projects")
        ui.onNodeWithContentDescription("Settings").performClick()
        visible("Appearance")
        capture("tablet")
    }
}
