package dev.vis.weather.wear

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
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
import dev.vis.weather.wear.tile.tileLayout
import dev.vis.weather.wear.ui.Look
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

    private fun render(name: String, data: TileData?) {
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
        val root = tileLayout(context, device, scope, data)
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
    }

    @Test
    fun sunny() = render("tile_sunny", TileData("Ghent", "12°", "Sunny", "↑14° ↓3°", Look.CLEAR_DAY, R.drawable.ic_launcher_mono_sunny))

    @Test
    fun longTextsImperial() = render(
        "tile_long_texts",
        TileData(LONG_PLACE.name, "-17°", "Thunderstorm with hail", "↑-6° ↓-24°", Look.THUNDER_NIGHT, R.drawable.ic_launcher_mono_stormy),
    )

    @Test
    fun setup() = render("tile_setup", null)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun watches() = Watch.entries.map { arrayOf<Any>(it) }
    }
}
