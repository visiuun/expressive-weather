package dev.vis.weather.wear

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import androidx.test.core.app.ApplicationProvider
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.rendering.ComplicationDrawable
import androidx.wear.watchface.complications.rendering.ComplicationStyle
import com.github.takahirom.roborazzi.captureRoboImage
import dev.vis.weather.wear.complication.ComplicationValues
import dev.vis.weather.wear.complication.rainComplication
import dev.vis.weather.wear.complication.weatherComplication
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import kotlin.math.roundToInt

/**
 * Draws the complications the way a watch face does (with the standard ComplicationDrawable)
 * in a round slot and a wide slot, and fails if text or icons spill out of the slot.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ComplicationScreenshotTest(private val watch: Watch) {

    @Before
    fun setUp() = watch.apply()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val usual = ComplicationValues("12°", 12f, 3f, 14f, "Partly cloudy", "Ghent", R.drawable.ic_glyph_partly, 40f)
    private val extreme = ComplicationValues(
        "-17°", -17f, -24f, -6f, "Heavy snow showers", LONG_PLACE.name, R.drawable.ic_glyph_snowy, 100f,
    )

    private fun draw(name: String, data: ComplicationData?, wide: Boolean) {
        requireNotNull(data) { "$name: no data for this type" }
        val density = context.resources.displayMetrics.density
        // Typical slots: a 52 dp circle on a 192–227 dp face, and a 150 × 48 dp long-text bar.
        val w = ((if (wide) 150 else 52) * density).roundToInt()
        val h = ((if (wide) 48 else 52) * density).roundToInt()
        val drawable = ComplicationDrawable(context).apply {
            activeStyle.backgroundColor = Color.rgb(30, 30, 30)
            activeStyle.borderStyle = ComplicationStyle.BORDER_STYLE_NONE
            setComplicationData(data, false)
            currentTime = Instant.ofEpochSecond(NOW)
            bounds = Rect(0, 0, w, h)
        }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply { drawColor(Color.BLACK) }.also { drawable.draw(it) }
        bitmap.captureRoboImage(screenshotPath(watch, "complication_$name"))

        // Content (text, icon, gauge) must stay inside the slot's shape: a circle, or a pill for the wide slot.
        var outside = 0
        var content = 0
        val r = h / 2f
        for (y in 0 until h) for (x in 0 until w) {
            val c = bitmap.getPixel(x, y)
            if (maxOf(Color.red(c), Color.green(c), Color.blue(c)) <= 60) continue
            content++
            val cx = if (wide) x.toFloat().coerceIn(r, w - r) else w / 2f
            val dx = x + 0.5f - cx
            val dy = y + 0.5f - h / 2f
            if (dx * dx + dy * dy > r * r) outside++
        }
        assertTrue("${watch.name}/$name draws nothing", content > 0)
        assertTrue("${watch.name}/$name draws $outside pixels outside its slot", outside == 0)
    }

    @Test
    fun weatherShort() = draw("weather_short", weatherComplication(context, ComplicationType.SHORT_TEXT, usual), wide = false)

    @Test
    fun weatherShortExtreme() =
        draw("weather_short_extreme", weatherComplication(context, ComplicationType.SHORT_TEXT, extreme), wide = false)

    @Test
    fun weatherRanged() = draw("weather_ranged", weatherComplication(context, ComplicationType.RANGED_VALUE, usual), wide = false)

    @Test
    fun weatherRangedExtreme() =
        draw("weather_ranged_extreme", weatherComplication(context, ComplicationType.RANGED_VALUE, extreme), wide = false)

    @Test
    fun weatherIcon() = draw("weather_icon", weatherComplication(context, ComplicationType.MONOCHROMATIC_IMAGE, usual), wide = false)

    @Test
    fun weatherLong() = draw("weather_long", weatherComplication(context, ComplicationType.LONG_TEXT, usual), wide = true)

    @Test
    fun weatherLongExtreme() =
        draw("weather_long_extreme", weatherComplication(context, ComplicationType.LONG_TEXT, extreme), wide = true)

    @Test
    fun rainShort() = draw("rain_short", rainComplication(context, ComplicationType.SHORT_TEXT, extreme), wide = false)

    @Test
    fun rainRanged() = draw("rain_ranged", rainComplication(context, ComplicationType.RANGED_VALUE, usual), wide = false)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun watches() = (Watch.entries - Watch.LARGE_LARGEST_FONT).map { arrayOf<Any>(it) }
    }
}
