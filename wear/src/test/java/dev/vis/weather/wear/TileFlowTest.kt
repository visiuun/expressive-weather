package dev.vis.weather.wear

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.expression.VersionBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.testing.TestTileClient
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.Prefs
import dev.vis.weather.wear.tile.WeatherTileService
import android.os.Looper
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Runs the Tile the way the watch does: a tile request, then a resources request for its version. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TileFlowTest {

    private val device = DeviceParametersBuilders.DeviceParameters.Builder()
        .setScreenWidthDp(227).setScreenHeightDp(227).setScreenDensity(2f)
        .setScreenShape(DeviceParametersBuilders.SCREEN_SHAPE_ROUND)
        .setDevicePlatform(DeviceParametersBuilders.DEVICE_PLATFORM_WEAR_OS)
        .setRendererSchemaVersion(VersionBuilders.VersionInfo.Builder().setMajor(1).setMinor(500).build())
        .build()

    private fun images(client: TestTileClient<WeatherTileService>): Pair<String, Set<String>> {
        val tile = client.requestTile(RequestBuilders.TileRequest.Builder().setDeviceConfiguration(device).build()).await()
        val res = client.requestTileResourcesAsync(
            RequestBuilders.ResourcesRequest.Builder().setVersion(tile.resourcesVersion).setDeviceConfiguration(device).build(),
        ).await()
        val used = imageIds(tile.tileTimeline!!.timelineEntries.first().layout!!.root!!)
        println("version=${tile.resourcesVersion} used=$used served=${res.idToImageMapping.keys}")
        assertTrue("images $used missing from resources ${res.idToImageMapping.keys}", res.idToImageMapping.keys.containsAll(used))
        return tile.resourcesVersion to used
    }

    private fun <T> ListenableFuture<T>.await(): T {
        repeat(500) {
            shadowOf(Looper.getMainLooper()).idle()
            if (isDone) return get()
            Thread.sleep(10)
        }
        error("timed out")
    }

    private fun imageIds(e: LayoutElementBuilders.LayoutElement): Set<String> = when (e) {
        is LayoutElementBuilders.Image -> setOfNotNull(e.resourceId?.value)
        is LayoutElementBuilders.Box -> e.contents.flatMap(::imageIds).toSet()
        is LayoutElementBuilders.Column -> e.contents.flatMap(::imageIds).toSet()
        is LayoutElementBuilders.Row -> e.contents.flatMap(::imageIds).toSet()
        else -> emptySet()
    }

    @Test
    fun resourcesFollowTheLayoutAfterTheAppFindsAPlace() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = WeatherTileService()
        val client = TestTileClient(service, { it.run() })

        val (before, _) = images(client)

        Prefs(context).currentPlace = GHENT
        ForecastRepo.remember(GHENT, fakeForecast())
        val (after, used) = images(client)

        assertTrue("the weather layout shows an icon", used.isNotEmpty())
        assertTrue("resources version must change when the images change", before != after)
    }
}
