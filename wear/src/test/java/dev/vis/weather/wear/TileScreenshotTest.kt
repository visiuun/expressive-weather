package dev.vis.weather.wear

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ProtoLayoutScope
import androidx.wear.protolayout.expression.VersionBuilders
import androidx.wear.tiles.renderer.TileRenderer
import com.github.takahirom.roborazzi.captureRoboImage
import dev.vis.weather.wear.tile.TileData
import dev.vis.weather.wear.tile.TileHour
import dev.vis.weather.wear.tile.hourlyTileLayout
import dev.vis.weather.wear.tile.tileLayout
import org.junit.Assert.assertEquals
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
        assertInsideRoundScreen(bitmap, "${watch.name}/$name")
        bitmap.captureRoboImage(screenshotPath(watch, name))
        return bitmap
    }

    private fun check(
        name: String,
        data: TileData?,
        layout: (Context, DeviceParametersBuilders.DeviceParameters, ProtoLayoutScope, TileData?) -> LayoutElementBuilders.LayoutElement = ::tileLayout,
    ) {
        render(name, data, layout)
    }

    @Test
    fun sunny() = check("tile_sunny", TileData("Ghent", "12°", "Sunny", "↑14° ↓3°", R.drawable.ic_glyph_sunny))

    @Test
    fun longTextsImperial() = check(
        "tile_long_texts",
        TileData(LONG_PLACE.name, "-17°", "Thunderstorm with hail", "↑-6° ↓-24°", R.drawable.ic_glyph_stormy),
    )

    private val hours = listOf(
        TileHour("14:00", "12°", R.drawable.ic_glyph_partly),
        TileHour("15:00", "11°", R.drawable.ic_glyph_rainy),
        TileHour("16:00", "9°", R.drawable.ic_glyph_rainy),
        TileHour("17:00", "8°", R.drawable.ic_glyph_partly_night),
    )

    @Test
    fun hourly() = check(
        "tile_hourly",
        TileData("Ghent", "12°", "Sunny", "↑14° ↓3°", R.drawable.ic_glyph_rainy, hours),
        ::hourlyTileLayout,
    )

    @Test
    fun hourlyWidest() = check(
        "tile_hourly_12h_long",
        TileData(
            LONG_PLACE.name, "-17°", "Snow", "", R.drawable.ic_glyph_snowy,
            listOf("10 PM", "11 PM", "12 AM", "1 AM").map { TileHour(it, "-17°", R.drawable.ic_glyph_snowy) },
        ),
        ::hourlyTileLayout,
    )

    /** With a theme on the watch, the Tile takes its colours: the button is drawn in the system's primary colour. */
    @Test
    fun watchTheme() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.Global.putInt(context.contentResolver, "dynamic_color_theme_enabled", 1)
        val bitmap = render("tile_watch_theme", TileData("Ghent", "12°", "Sunny", "↑14° ↓3°", R.drawable.ic_glyph_sunny))
        val button = bitmap.getPixel(bitmap.width / 2, (bitmap.height * 0.94f).toInt())
        assertEquals(Integer.toHexString(context.getColor(android.R.color.system_primary_fixed)), Integer.toHexString(button))
    }

    @Test
    fun setup() = check("tile_setup", null)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun watches() = Watch.entries.map { arrayOf<Any>(it) }
    }
}
