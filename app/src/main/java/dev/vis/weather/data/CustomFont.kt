package dev.vis.weather.data

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * A font the user picked from their own files. It's copied into the app, checked before it's used, and goes along
 * in backups. [Settings.customFont] is "<number>|<name>": the number belongs to the file, so a new import is never
 * mistaken for the one before it.
 */
object CustomFont {
    private const val MAX_BYTES = 10 * 1024 * 1024
    private const val PREFIX = "custom_font_"

    fun name(id: String): String = id.substringAfter('|', "")

    /** The font file, or null when there is none (any more). */
    fun file(context: Context, id: String): File? = id.substringBefore('|').toLongOrNull()
        ?.let { File(context.filesDir, "$PREFIX$it.ttf") }?.takeIf { it.exists() }

    /** Copies the font at [uri] into the app. Returns its id, or null when it isn't a font the app can use. */
    fun import(context: Context, uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readAtMost(MAX_BYTES) } ?: return null
        val file = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        store(context, bytes, file?.substringBeforeLast('.').orEmpty())
    }.getOrNull()

    private fun store(context: Context, bytes: ByteArray, name: String): String? {
        if (!SfntInfo.isFont(bytes)) return null
        val number = System.currentTimeMillis()
        val out = File(context.filesDir, "$PREFIX$number.ttf")
        val ok = runCatching {
            out.writeBytes(bytes)
            // Every number in the app is drawn with it, so a font without digits is no use.
            val paint = Paint().apply { typeface = Typeface.createFromFile(out) }
            (0..9).all { paint.hasGlyph("$it") }
        }.getOrDefault(false)
        if (!ok) {
            out.delete()
            return null
        }
        context.filesDir.listFiles { f -> f.name.startsWith(PREFIX) && f != out }?.forEach { it.delete() }
        return "$number|${name.trim().take(60).ifEmpty { "Font" }}"
    }

    fun export(context: Context, s: Settings): JSONObject? = file(context, s.customFont)?.let { f ->
        JSONObject().put("name", name(s.customFont)).put("data", Base64.encodeToString(f.readBytes(), Base64.NO_WRAP))
    }

    /** Puts a font from a backup back; "" when the backup has none or it can't be used. */
    fun restore(context: Context, o: JSONObject?): String = runCatching {
        o?.let { store(context, Base64.decode(it.getString("data"), Base64.DEFAULT), it.optString("name")) }
    }.getOrNull().orEmpty()

    // ---- for widgets, which draw their numbers themselves

    private var loaded: Pair<String, Typeface?>? = null

    /** The font the user chose for reading, when that's their own one. */
    fun typeface(context: Context, s: Settings): Typeface? {
        if (s.readingFont != ReadingFont.CUSTOM) return null
        synchronized(this) {
            loaded?.takeIf { it.first == s.customFont }?.let { return it.second }
            val f = file(context, s.customFont)
            val face = runCatching {
                val weights = f?.let { SfntInfo.weights(it) }
                when {
                    f == null -> null
                    Build.VERSION.SDK_INT >= 26 && weights != null ->
                        Typeface.Builder(f).setFontVariationSettings("'wght' ${500.coerceIn(weights)}").build()
                    else -> Typeface.createFromFile(f)
                }
            }.getOrNull()
            loaded = s.customFont to face
            return face
        }
    }
}

/** The little the app needs to know about a font file before handing it to Android. */
object SfntInfo {
    /** TrueType or OpenType outlines; collections (.ttc) and web fonts aren't usable here. */
    fun isFont(bytes: ByteArray): Boolean = bytes.size > 12 &&
        ByteBuffer.wrap(bytes).getInt(0).let { it == 0x00010000 || it == 0x4F54544F /* OTTO */ || it == 0x74727565 /* true */ }

    fun weights(file: File): IntRange? = runCatching {
        RandomAccessFile(file, "r").use { f -> weights(f.channel.map(FileChannel.MapMode.READ_ONLY, 0, f.length())) }
    }.getOrNull()

    /** The range of the weight axis of a variable font, or null for a font with one weight. */
    fun weights(b: ByteBuffer): IntRange? = runCatching {
        fun u16(at: Int) = b.getShort(at).toInt() and 0xFFFF
        val fvar = (0 until u16(4)).map { 12 + it * 16 }.firstOrNull { b.getInt(it) == tag("fvar") }
            ?.let { b.getInt(it + 8) } ?: return null
        val axes = fvar + u16(fvar + 4)
        (0 until u16(fvar + 8)).map { axes + it * u16(fvar + 10) }.firstOrNull { b.getInt(it) == tag("wght") }
            ?.let { (b.getInt(it + 4) shr 16)..(b.getInt(it + 12) shr 16) } // 16.16 fixed point: min, default, max
            ?.takeIf { !it.isEmpty() }
    }.getOrNull()

    private fun tag(s: String) = s.fold(0) { acc, c -> (acc shl 8) or c.code }
}
