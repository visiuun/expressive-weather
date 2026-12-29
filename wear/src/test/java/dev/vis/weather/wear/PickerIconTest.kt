package dev.vis.weather.wear

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import dev.vis.weather.wear.tile.DailyTileService
import dev.vis.weather.wear.tile.HourlyTileService
import dev.vis.weather.wear.tile.NowHoursTileService
import dev.vis.weather.wear.tile.WeatherTileService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The watch lists Tiles and complications with their icon as it is, untinted, on a dark background. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PickerIconTest {
    @Test
    fun iconsShowOnADarkBackground() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val pm = context.packageManager
        val listed = pm.getPackageInfo(context.packageName, PackageManager.GET_SERVICES).services.orEmpty()
            .filter { it.name.startsWith("dev.vis.weather.") && it.permission.orEmpty().startsWith("com.google.android.wearable.permission.BIND_") }
        assertEquals("Tiles and complications", 6, listed.size)
        for (service in listed) {
            val icon = service.loadIcon(pm)
            val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, SIZE, SIZE)
            icon.draw(Canvas(bitmap).apply { drawColor(DARK) })
            val best = (0 until SIZE * SIZE).maxOf { ColorUtils.calculateContrast(bitmap.getPixel(it % SIZE, it / SIZE), DARK) }
            assertTrue("${service.name}: contrast $best", best >= 4.5)
        }
    }

    /** Wear OS draws this icon at the top of the Tile, where people expect the app's own. */
    @Test
    fun tilesShowTheAppIcon() {
        val context: Context = ApplicationProvider.getApplicationContext()
        for (tile in listOf(WeatherTileService::class.java, HourlyTileService::class.java, DailyTileService::class.java, NowHoursTileService::class.java)) {
            val service = context.packageManager.getServiceInfo(ComponentName(context, tile), 0)
            assertEquals(tile.simpleName, R.mipmap.ic_launcher, service.icon)
        }
    }

    private companion object {
        const val SIZE = 96
        val DARK = Color.rgb(30, 30, 30)
    }
}
