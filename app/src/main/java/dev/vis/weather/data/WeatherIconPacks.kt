package dev.vis.weather.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.min

/**
 * Weather icons from outside the app: icon packs installed as their own apps (the formats of Breezy
 * Weather, Geometric Weather and Chronus) or an icon font that uses the character codes of
 * Erik Flowers' "Weather Icons".
 *
 * Only pictures are read from a pack; its code never runs. Anything missing (an icon, or the whole pack
 * after it was uninstalled) falls back to the app's own icons.
 */
object WeatherIconPacks {
    /** [Settings.iconPack] of the built-in icons. */
    const val BUILT_IN = ""
    private const val PACK = "pack:"
    private const val FONT = "font:"
    private const val FONT_FILE = "weather_icons.ttf"
    private const val MAX_FONT_BYTES = 8 * 1024 * 1024

    private val PROVIDER_PREFIXES = listOf("org.breezyweather", "com.wangdaye.geometricweather")
    private const val CHRONUS_CATEGORY = "com.dvtonder.chronus.ICON_PACK"

    data class Pack(val id: String, val name: String)

    fun isFont(id: String) = id.startsWith(FONT)

    private fun intents() = PROVIDER_PREFIXES.map { Intent("$it.ICON_PROVIDER") } +
        Intent(Intent.ACTION_MAIN).addCategory(CHRONUS_CATEGORY)

    fun installed(context: Context): List<Pack> {
        val pm = context.packageManager
        return intents().flatMap { runCatching { pm.queryIntentActivities(it, 0) }.getOrDefault(emptyList()) }
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { Pack(PACK + it.packageName, pm.getApplicationLabel(it).toString()) }
            .sortedBy { it.name.lowercase() }
    }

    // ---- drawing

    private class Loaded(val res: Resources, val pkg: String, val filter: Map<String, String>)

    private val packs = HashMap<String, Loaded?>()
    private val none = createBitmap(1, 1)
    private val cache = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /**
     * The icon for a WMO weather [code], or null when the built-in one should be drawn. Fonts have no colours of
     * their own: they come back as a white mask to tint, and only when [mono] icons are wanted.
     */
    fun bitmap(context: Context, id: String, code: Int, isDay: Boolean, px: Int, mono: Boolean): Bitmap? {
        if (id == BUILT_IN || isFont(id) != mono) return null
        val key = "$id|$code|$isDay|$px"
        cache.get(key)?.let { return it.takeIf { b -> b !== none } }
        // Packs are other people's files: whatever goes wrong with one, the app's own icons still show.
        val bmp = try {
            if (isFont(id)) drawGlyph(context, code, isDay, px) else drawFromPack(context, id.removePrefix(PACK), code, isDay, px)
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
        cache.put(key, bmp ?: none)
        return bmp
    }

    /** Forgets loaded packs, so one that was just installed, updated or removed is read again. */
    fun reload() {
        synchronized(packs) { packs.clear() }
        cache.evictAll()
    }

    private fun drawFromPack(context: Context, pkg: String, code: Int, isDay: Boolean, px: Int): Bitmap? {
        val p = synchronized(packs) { packs.getOrPut(pkg) { load(context, pkg) } } ?: return null
        val id = names(code, isDay).firstNotNullOfOrNull { n ->
            p.res.getIdentifier(p.filter[n] ?: n, "drawable", p.pkg).takeIf { it != 0 }
                ?: p.res.getIdentifier(p.filter[n] ?: n, "mipmap", p.pkg).takeIf { it != 0 }
        } ?: return null
        val d = ResourcesCompat.getDrawable(p.res, id, null)?.mutate() ?: return null
        val w = d.intrinsicWidth.takeIf { it > 0 } ?: px
        val h = d.intrinsicHeight.takeIf { it > 0 } ?: px
        val k = px / max(w, h).toFloat()
        val dw = (w * k).toInt().coerceAtLeast(1)
        val dh = (h * k).toInt().coerceAtLeast(1)
        d.setBounds((px - dw) / 2, (px - dh) / 2, (px - dw) / 2 + dw, (px - dh) / 2 + dh)
        return createBitmap(px, px).also { d.draw(Canvas(it)) }
    }

    private fun load(context: Context, pkg: String): Loaded? = runCatching {
        val pm = context.packageManager
        val app = pm.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
        val res = pm.getResourcesForApplication(app)
        Loaded(res, pkg, filter(pm, app, res))
    }.getOrNull()

    /** The pack's own list of "standard name → file name", for packs that reuse one picture for several conditions. */
    private fun filter(pm: PackageManager, app: ApplicationInfo, res: Resources): Map<String, String> {
        val metas = listOfNotNull(app.metaData) + PROVIDER_PREFIXES.flatMap { prefix ->
            runCatching {
                pm.queryIntentActivities(Intent("$prefix.ICON_PROVIDER").setPackage(app.packageName), PackageManager.GET_META_DATA)
                    .mapNotNull { it.activityInfo.metaData }
            }.getOrDefault(emptyList())
        }
        val id = metas.firstNotNullOfOrNull { m ->
            PROVIDER_PREFIXES.firstNotNullOfOrNull { p -> m.getInt("$p.DRAWABLE_FILTER", 0).takeIf { it != 0 } }
        } ?: return emptyMap()
        val out = HashMap<String, String>()
        runCatching {
            res.getXml(id).use { xml ->
                while (xml.next() != XmlPullParser.END_DOCUMENT) {
                    if (xml.eventType != XmlPullParser.START_TAG || xml.name != "item") continue
                    val name = xml.getAttributeValue(null, "name") ?: continue
                    out[name] = xml.getAttributeValue(null, "value") ?: continue
                }
            }
        }
        return out
    }

    /** Resource names to try, best first: the Breezy/Geometric names, then Chronus' numbers. */
    private fun names(code: Int, isDay: Boolean): List<String> {
        val hail = code == 96 || code == 99
        val (words, numbers) = when (WeatherInfo.sky(code)) {
            Sky.CLEAR -> listOf("clear") to listOf(if (isDay) 32 else 31)
            Sky.PARTLY -> listOf("partly_cloudy") to listOf(if (isDay) 30 else 29)
            Sky.CLOUDY -> listOf("cloudy") to listOf(26)
            Sky.FOG -> listOf("fog", "haze") to listOf(20, 21)
            Sky.DRIZZLE -> listOf("rain") to listOf(9, 12)
            Sky.RAIN -> listOf("rain") to listOf(12, 11)
            Sky.FREEZING -> listOf("sleet", "rain") to listOf(10, 5, 12)
            Sky.SNOW -> listOf("snow") to listOf(16)
            Sky.THUNDER -> (if (hail) listOf("thunderstorm", "hail", "thunder") else listOf("thunderstorm", "thunder")) to listOf(4)
        }
        val time = if (isDay) listOf("day", "night") else listOf("night", "day")
        return words.flatMap { w -> time.map { "weather_${w}_$it" } } + numbers.map { "weather_$it" }
    }

    // ---- icon font

    private fun fontFile(context: Context) = File(context.filesDir, FONT_FILE)

    private var typeface: Pair<Long, Typeface>? = null

    private fun font(context: Context): Typeface? = synchronized(this) {
        val f = fontFile(context)
        if (!f.exists()) return null
        typeface?.takeIf { it.first == f.lastModified() }?.second
            ?: Typeface.createFromFile(f)?.also { typeface = f.lastModified() to it }
    }

    private fun glyph(code: Int, isDay: Boolean): String = when (WeatherInfo.sky(code)) {
        Sky.CLEAR -> if (isDay) "\uF00D" else "\uF02E"
        Sky.PARTLY -> if (isDay) "\uF002" else "\uF086"
        Sky.CLOUDY -> "\uF013"
        Sky.FOG -> "\uF014"
        Sky.DRIZZLE -> "\uF01C"
        Sky.RAIN -> "\uF019"
        Sky.FREEZING -> "\uF0B5"
        Sky.SNOW -> "\uF01B"
        Sky.THUNDER -> "\uF01E"
    }

    private fun drawGlyph(context: Context, code: Int, isDay: Boolean, px: Int): Bitmap? {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = font(context) ?: return null; textSize = px.toFloat() }
        val g = glyph(code, isDay)
        if (!p.hasGlyph(g)) return null
        val b = Rect()
        p.getTextBounds(g, 0, g.length, b)
        if (b.isEmpty) return null
        p.textSize *= min(px * 0.94f / b.width(), px * 0.94f / b.height())
        p.getTextBounds(g, 0, g.length, b)
        return createBitmap(px, px).also { Canvas(it).drawText(g, px / 2f - b.exactCenterX(), px / 2f - b.exactCenterY(), p) }
    }

    /**
     * Copies the font at [uri] into the app and returns its [Settings.iconPack] id,
     * or null when it isn't a font with the Weather Icons characters.
     */
    fun importFont(context: Context, uri: Uri): String? {
        val tmp = File(context.cacheDir, "icon_font.tmp")
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readAtMost(MAX_FONT_BYTES) } ?: return null
            tmp.writeBytes(bytes)
            val face = Typeface.createFromFile(tmp) ?: return null
            val paint = Paint().apply { typeface = face }
            if (listOf(0, 2, 3, 61, 71, 95).any { !paint.hasGlyph(glyph(it, true)) }) return null
            tmp.copyTo(fontFile(context), overwrite = true)
            reload()
            FONT + System.currentTimeMillis()
        } catch (_: Exception) {
            null
        } finally {
            tmp.delete()
        }
    }
}

/** Reads the whole stream, or fails once it turns out to be bigger than [limit]. */
internal fun java.io.InputStream.readAtMost(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    while (true) {
        val n = read(buf)
        if (n < 0) return out.toByteArray()
        if (out.size() + n > limit) throw IOException("File too large")
        out.write(buf, 0, n)
    }
}
