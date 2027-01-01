package dev.vis.weather.wear

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import dev.vis.weather.data.Place
import dev.vis.weather.data.UserAgent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sin

/** The rain around a place: a map, and the radar images to lay over it, oldest first. [frames] is null while loading. */
class Radar(val map: Bitmap?, val frames: List<Frame>?) {
    class Frame(val time: Long, val image: Bitmap)
}

fun interface RadarSource {
    /** Gives what there is so far, each time more is loaded. Ends with an empty list of frames when it can't be loaded. */
    fun around(context: Context, place: Place): Flow<Radar>
}

/**
 * Radar from RainViewer on a map from OpenStreetMap, the sources the phone app uses. To go easy on a watch's battery
 * and connection, it loads one fixed view of about 250 km with an image for every 20 minutes of the past 2 hours, and
 * keeps it for 10 minutes. Map tiles stay on the watch for a month.
 */
object RainViewer : RadarSource {
    const val WIDTH = 400
    const val HEIGHT = 264
    const val CREDIT = "RainViewer · ©\u00A0OpenStreetMap"
    private const val ZOOM = 7 // the closest RainViewer has
    private const val TILE = 340f // size of a tile in the picture
    private const val KEEP_MS = 10 * 60_000L
    private const val MAP_KEEP_MS = 30 * 86_400_000L
    private const val STEP = 2 // frames are 10 minutes apart

    private class Kept(val key: String, val at: Long, val radar: Radar)

    @Volatile private var kept: Kept? = null

    override fun around(context: Context, place: Place): Flow<Radar> = flow {
        kept?.takeIf { it.key == place.key && System.currentTimeMillis() - it.at < KEEP_MS }?.let { emit(it.radar); return@flow }
        val map = runCatching { mosaic(place) { x, y -> mapTile(context, x, y) } }.getOrNull()
        emit(Radar(map, null))
        val frames = ArrayList<Radar.Frame>()
        try {
            val root = JSONObject(get("https://api.rainviewer.com/public/weather-maps.json").decodeToString())
            val host = root.getString("host").trimEnd('/')
            val past = root.getJSONObject("radar").getJSONArray("past")
            // The newest first: that's the one to look at while the others load.
            for (i in past.length() - 1 downTo 0 step STEP) {
                val o = past.getJSONObject(i)
                val image = mosaic(place) { x, y -> decode(get("$host${o.getString("path")}/256/$ZOOM/$x/$y/2/1_1.png")) }
                frames.add(0, Radar.Frame(o.getLong("time"), image))
                emit(Radar(map, frames.toList()))
            }
            if (map != null && frames.isNotEmpty()) kept = Kept(place.key, System.currentTimeMillis(), Radar(map, frames.toList()))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            emit(Radar(map, frames.toList()))
        }
    }.flowOn(Dispatchers.IO)

    /** Draws the tiles around [place], which ends up in the middle, into one picture. */
    private suspend fun mosaic(place: Place, tile: suspend (Int, Int) -> Bitmap): Bitmap = coroutineScope {
        val n = 1 shl ZOOM
        val px = (place.lon + 180) / 360 * n
        val s = sin(place.lat.coerceIn(-85.05, 85.05) * PI / 180)
        val py = (0.5 - ln((1 + s) / (1 - s)) / (4 * PI)) * n
        val left = px - WIDTH / 2 / TILE
        val top = py - HEIGHT / 2 / TILE
        val xs = floor(left).toInt()..floor(left + WIDTH / TILE).toInt()
        val ys = (floor(top).toInt()..floor(top + HEIGHT / TILE).toInt()).filter { it in 0 until n }
        val tiles = xs.flatMap { x -> ys.map { y -> async { Triple(x, y, tile(x.mod(n), y)) } } }.awaitAll()
        createBitmap(WIDTH, HEIGHT).also { out ->
            val c = Canvas(out)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            tiles.forEach { (x, y, b) ->
                val dx = ((x - left) * TILE).toFloat()
                val dy = ((y - top) * TILE).toFloat()
                c.drawBitmap(b, null, RectF(dx, dy, dx + TILE, dy + TILE), paint)
            }
        }
    }

    private fun mapTile(context: Context, x: Int, y: Int): Bitmap {
        val f = File(File(context.cacheDir, "map").apply { mkdirs() }, "$ZOOM-$x-$y.png")
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < MAP_KEEP_MS) runCatching { return decode(f.readBytes()) }
        val bytes = get("https://tile.openstreetmap.org/$ZOOM/$x/$y.png")
        return decode(bytes).also { runCatching { f.writeBytes(bytes) } }
    }

    private fun decode(bytes: ByteArray): Bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: throw IOException("Not an image")

    private fun get(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("User-Agent", UserAgent.value)
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }
}
