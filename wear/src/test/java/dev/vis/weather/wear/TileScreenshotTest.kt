package dev.vis.weather.wear

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ProtoLayoutScope
import androidx.wear.protolayout.expression.VersionBuilders
import androidx.wear.tiles.renderer.TileRenderer
import com.github.takahirom.roborazzi.captureRoboImage
import dev.vis.weather.wear.tile.TileData
import dev.vis.weather.wear.tile.TileDay
import dev.vis.weather.wear.tile.TileHour
import dev.vis.weather.wear.tile.TileRain
import dev.vis.weather.wear.tile.dailyTileLayout
import dev.vis.weather.wear.tile.hourlyTileLayout
import dev.vis.weather.wear.tile.nowHoursTileLayout
import dev.vis.weather.wear.tile.tileLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

/** Renders the Tile with the real Tile renderer on each watch and checks it for clipping. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class TileScreenshotTest(private val watch: Watch) {

    @Before
    fun setUp() = watch.apply()

    private fun render(
        name: String,
        data: TileData?,
        layout: (Context, DeviceParametersBuilders.DeviceParameters, ProtoLayoutScope, TileData?) -> LayoutElementBuilders.LayoutElement = ::tileLayout,
    ): Bitmap {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val metrics = context.resources.displayMetrics
        val config = context.resources.configuration
        val device = DeviceParametersBuilders.DeviceParameters.Builder()
            .setScreenWidthDp(config.screenWidthDp)
            .setScreenHeightDp(config.screenHeightDp)
            .setScreenDensity(metrics.density)
            .setFontScale(config.fontScale)
            .setScreenShape(DeviceParametersBuilders.SCREEN_SHAPE_ROUND)
            .setDevicePlatform(DeviceParametersBuilders.DEVICE_PLATFORM_WEAR_OS)
            .setRendererSchemaVersion(VersionBuilders.VersionInfo.Builder().setMajor(1).setMinor(500).build())
            .build()
        val scope = ProtoLayoutScope(device.rendererSchemaVersion)
        val root = layout(context, device, scope, data)
        val layout = LayoutElementBuilders.Layout.Builder().setRoot(root).build()
        val resources = scope.collectResources()

        val size = (config.screenWidthDp * metrics.density).toInt()
        val parent = FrameLayout(context)
        parent.layoutParams = FrameLayout.LayoutParams(size, size)
        val future = TileRenderer(context, { it.run() }, { }).inflateAsync(layout, resources, parent)
        shadowOf(Looper.getMainLooper()).idle()
        val view: View = future.get(5, TimeUnit.SECONDS)
        if (view.parent == null) parent.addView(view)
        val spec = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        parent.measure(spec, spec)
        parent.layout(0, 0, size, size)
        shadowOf(Looper.getMainLooper()).idle()

        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply { drawColor(android.graphics.Color.BLACK) }.also { parent.draw(it) }
        // Saved first, so a failing check still leaves the image to look at.
        bitmap.captureRoboImage(screenshotPath(watch, name))
        assertInsideRoundScreen(bitmap, "${watch.name}/$name")
        assertNothingCutOff(parent, name)
        return bitmap
    }

    /**
     * The Tile renderer cuts off what doesn't fit in its slot, well inside the round screen. So every
     * text must have room for its full height, every icon must keep its shape, and only the place and
     * the condition may end in "…".
     */
    private fun assertNothingCutOff(view: View, name: String) {
        val where = "${watch.name}/$name"
        when (view) {
            is ViewGroup -> for (i in 0 until view.childCount) {
                val child = view.getChildAt(i)
                assertTrue(
                    "$where: ${child.javaClass.simpleName} is ${child.bottom} px down in ${view.height} px",
                    child.top >= 0 && child.bottom <= view.height && child.left >= 0 && child.right <= view.width,
                )
                assertNothingCutOff(child, name)
            }
            is TextView -> {
                val layout = view.layout
                assertTrue("$where: '${view.text}' needs ${layout.height} px, has ${view.height}", layout.height <= view.height)
                if (view.text.length <= SHORT_TEXT) {
                    assertEquals("$where: '${view.text}' ends in …", 0, layout.getEllipsisCount(layout.lineCount - 1))
                }
            }
            is ImageView -> assertEquals("$where: an icon is squashed", view.width, view.height)
        }
    }

    private fun check(
        name: String,
        data: TileData?,
        layout: (Context, DeviceParametersBuilders.DeviceParameters, ProtoLayoutScope, TileData?) -> LayoutElementBuilders.LayoutElement = ::tileLayout,
    ) {
        render(name, data, layout)
    }

    @Test
    fun sunny() = check("tile_sunny", TileData("Ghent", "12°", "Sunny", "↑14°", "↓3°", R.drawable.ic_glyph_sunny, "9°", TileRain("40%", true), "22 km/h", "22"))

    @Test
    fun longTextsImperial() = check(
        "tile_long_texts",
        TileData(LONG_PLACE.name, "-17°", "Thunderstorm with hail", "↑-6°", "↓-24°", R.drawable.ic_glyph_stormy, "-29°", TileRain("100%", true), "118 km/h", "118"),
    )

    private val hours = listOf(
        TileHour("14:00", "12°", R.drawable.ic_glyph_partly, TileRain("5%", false)),
        TileHour("15:00", "11°", R.drawable.ic_glyph_rainy, TileRain("60%", true)),
        TileHour("16:00", "9°", R.drawable.ic_glyph_rainy, TileRain("80%", true)),
        TileHour("17:00", "8°", R.drawable.ic_glyph_partly_night, TileRain("20%", true)),
    )

    @Test
    fun hourly() = check(
        "tile_hourly",
        TileData("Ghent", "12°", "Sunny", "↑14°", "↓3°", R.drawable.ic_glyph_rainy, "9°", TileRain("80%", true), "22 km/h", "22", hours),
        ::hourlyTileLayout,
    )

    private val days = listOf(
        TileDay("Mon", R.drawable.ic_glyph_cloudy, "13°", "3°"),
        TileDay("Tue", R.drawable.ic_glyph_rainy, "16°", "4°"),
        TileDay("Wed", R.drawable.ic_glyph_sunny, "18°", "5°"),
        TileDay("Thu", R.drawable.ic_glyph_partly, "17°", "5°"),
    )

    private val typical = TileData("Ghent", "12°", "Sunny", "↑14°", "↓3°", R.drawable.ic_glyph_sunny, "9°", TileRain("80%", true), "22 km/h", "22", hours, days)

    private val widest = TileData(
        LONG_PLACE.name, "-17°", "Snow", "↑-6°", "↓-24°", R.drawable.ic_glyph_snowy, "-29°", TileRain("100%", true), "118 km/h", "118",
        listOf("10 PM", "11 PM", "12 AM", "1 AM").map { TileHour(it, "-17°", R.drawable.ic_glyph_snowy, TileRain("100%", true)) },
        // Portuguese has the longest short names of days.
        listOf("seg.", "ter.", "qua.", "qui.").map { TileDay(it, R.drawable.ic_glyph_snowy, "-17°", "-24°") },
    )

    @Test
    fun hourlyWidest() = check("tile_hourly_12h_long", widest, ::hourlyTileLayout)

    @Test
    fun daily() = check("tile_daily", typical, ::dailyTileLayout)

    @Test
    fun dailyWidest() = check("tile_daily_long", widest, ::dailyTileLayout)

    @Test
    fun nowHours() = check("tile_now_hours", typical, ::nowHoursTileLayout)

    @Test
    fun nowHoursWidest() = check("tile_now_hours_12h_long", widest, ::nowHoursTileLayout)

    /** With a theme on the watch, the Tile takes its colours: a likely chance of rain is drawn in the system's primary colour. */
    @Test
    fun watchTheme() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.Global.putInt(context.contentResolver, "dynamic_color_theme_enabled", 1)
        val bitmap = render("tile_watch_theme", TileData("Ghent", "12°", "Sunny", "↑14°", "↓3°", R.drawable.ic_glyph_sunny, "9°", TileRain("40%", true), "22 km/h", "22"))
        val primary = context.getColor(android.R.color.system_primary_fixed)
        val drawn = (0 until bitmap.height).any { y -> (0 until bitmap.width).any { x -> bitmap.getPixel(x, y) == primary } }
        assertTrue("nothing is drawn in the system's primary colour ${Integer.toHexString(primary)}", drawn)
    }

    @Test
    fun setup() = check("tile_setup", null)

    companion object {
        /** The longest value on a Tile, "118 km/h". Longer texts are a place or a condition. */
        private const val SHORT_TEXT = 8

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun watches() = Watch.entries.map { arrayOf<Any>(it) }
    }
}
