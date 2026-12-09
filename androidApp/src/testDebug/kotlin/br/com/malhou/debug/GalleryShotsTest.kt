package br.com.malhou.debug

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Looper
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Local screenshots of the debug gallery, with a fake status bar and gesture
 * bar drawn on top so text hidden under them shows up.
 * Run: ./gradlew :androidApp:testDebugUnitTest -Pshots --tests '*GalleryShotsTest*'
 * Output: androidApp/build/shots/
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class GalleryShotsTest(private val screen: String, private val fontScale: Float) {
    @Test
    fun capture() {
        assumeTrue(System.getProperty("malhou.shots") == "true")
        RuntimeEnvironment.setFontScale(fontScale)
        val intent =
            Intent(ApplicationProvider.getApplicationContext(), GalleryActivity::class.java)
                .putExtra("screen", screen)
        ActivityScenario.launch<GalleryActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                val decor = activity.window.decorView
                val density = activity.resources.displayMetrics.density
                val top = (STATUS_DP * density).toInt()
                val bottom = (NAV_DP * density).toInt()
                val insets =
                    WindowInsetsCompat.Builder()
                        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0))
                        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom))
                        .build()
                ViewCompat.dispatchApplyWindowInsets(decor, insets)
                shadowOf(Looper.getMainLooper()).idle()
                decor.overlay.add(SystemBars(top, bottom, density).apply { setBounds(0, 0, decor.width, decor.height) })
            }
            shadowOf(Looper.getMainLooper()).idle()
            val suffix = if (fontScale == 1f) "" else "_font${(fontScale * 10).toInt()}"
            scenario.onActivity { it.window.decorView.captureRoboImage("build/shots/$screen$suffix.png") }
        }
    }

    /** Translucent status bar with a clock, and a gesture pill, like a real phone. */
    private class SystemBars(val top: Int, val bottom: Int, val density: Float) : Drawable() {
        private val bar = Paint().apply { color = Color.argb(150, 0, 0, 0) }
        private val text =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 14 * density
            }
        private val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(200, 255, 255, 255) }

        override fun draw(canvas: Canvas) {
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            canvas.drawRect(0f, 0f, w, top.toFloat(), bar)
            canvas.drawText("12:30", 16 * density, top * 0.7f, text)
            canvas.drawText("▼◢ 87%", w - 80 * density, top * 0.7f, text)
            canvas.drawRect(0f, h - bottom, w, h, bar)
            val pw = 108 * density
            canvas.drawRoundRect(
                (w - pw) / 2,
                h - bottom / 2f - 2 * density,
                (w + pw) / 2,
                h - bottom / 2f + 2 * density,
                4 * density,
                4 * density,
                pill,
            )
        }

        override fun setAlpha(alpha: Int) = Unit

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    companion object {
        const val STATUS_DP = 32
        const val NAV_DP = 24

        val SCREENS =
            listOf(
                "home", "home_empty", "routines", "templates", "routine_edit",
                "active", "active_rest", "active_rest_bar",
                "done", "selector", "review", "birth", "parq", "termo", "blocked",
                "picker", "history", "history_detail", "suggestion",
            )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}@{1}")
        fun params(): List<Array<Any>> = SCREENS.flatMap { listOf(arrayOf<Any>(it, 1f), arrayOf<Any>(it, 1.3f)) }
    }
}
