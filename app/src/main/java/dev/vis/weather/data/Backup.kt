package dev.vis.weather.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import dev.vis.weather.BuildConfig
import dev.vis.weather.alerts.AlertPrefs
import dev.vis.weather.alerts.AlertScheduler
import dev.vis.weather.ui.theme.SecretThemes
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Settings (with the user's own font), places, family & friends and alerts as one JSON file, saved and opened with the system file
 * picker. Forecasts, statistics and the last known location are left out: the first two belong to the
 * device, and the last one is nobody else's business.
 */
object Backup {
    private const val APP = "expressive-weather"
    private const val FORMAT = 1
    private const val MAX_BYTES = 32 * 1024 * 1024
    const val MIME = "application/json"

    fun fileName(): String = "expressive-weather-backup-${java.time.LocalDate.now()}.json"

    fun create(context: Context, prefs: Prefs): String = JSONObject()
        .put("app", APP)
        .put("format", FORMAT)
        .put("version", BuildConfig.VERSION_NAME)
        .put("created", Instant.now().toString())
        .put("settings", prefs.exportSettings())
        .put("places", prefs.exportPlaces())
        .put("friends", JSONArray().apply {
            Friends.all(context).forEach { f ->
                put(
                    JSONObject().put("name", f.name).put("place", f.place.toJson()).apply {
                        f.photo?.let { p -> runCatching { java.io.File(p).readBytes() }.getOrNull() }
                            ?.let { put("photo", Base64.encodeToString(it, Base64.NO_WRAP)) }
                    },
                )
            }
        })
        .put("alerts", AlertPrefs.get(context).export())
        .put("secret_themes", JSONArray(SecretThemes.unlocked(context).map { it.id }))
        .apply { CustomFont.export(context, prefs.settings.value)?.let { put("font", it) } }
        .toString(2)

    fun write(context: Context, prefs: Prefs, uri: Uri) {
        // "wt": replacing a longer file must not leave its old end behind.
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw java.io.IOException("Can't open file")
        out.use { it.write(create(context, prefs).toByteArray()) }
    }

    /** A checked backup, ready to [restore]. */
    class Contents internal constructor(
        internal val settings: JSONObject,
        internal val places: List<Place>,
        internal val friends: List<Pair<Friend, ByteArray?>>,
        internal val alerts: JSONObject,
        internal val secretThemes: List<String>,
        internal val font: JSONObject?,
    ) {
        val placeCount: Int get() = places.size
        val friendCount: Int get() = friends.size
    }

    /** Reads and checks the whole file before anything is changed; null when it isn't a usable backup. */
    fun read(context: Context, uri: Uri): Contents? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { parse(it.readAtMost(MAX_BYTES).decodeToString()) }
    }.getOrNull()

    fun parse(text: String): Contents? = runCatching {
        val o = JSONObject(text)
        if (o.getString("app") != APP || o.getInt("format") !in 1..FORMAT) return null
        val friends = o.getJSONArray("friends")
        val secrets = o.optJSONArray("secret_themes") ?: JSONArray()
        Contents(
            settings = o.getJSONObject("settings"),
            places = o.getJSONArray("places").toPlaces(),
            friends = (0 until friends.length()).map { i ->
                val f = friends.getJSONObject(i)
                val photo = f.optString("photo").takeIf { it.isNotEmpty() }?.let { Base64.decode(it, Base64.DEFAULT) }
                Friend(Friends.newId(), f.getString("name"), f.getJSONObject("place").toPlace()) to photo
            },
            alerts = o.getJSONObject("alerts"),
            secretThemes = (0 until secrets.length()).map { secrets.getString(it) },
            font = o.optJSONObject("font"),
        )
    }.getOrNull()

    fun restore(context: Context, prefs: Prefs, c: Contents) {
        prefs.importSettings(c.settings)
        val font = CustomFont.restore(context, c.font)
        prefs.updateSettings {
            it.copy(customFont = font, readingFont = if (font.isEmpty() && it.readingFont == ReadingFont.CUSTOM) ReadingFont.NONE else it.readingFont)
        }
        prefs.places = c.places
        Friends.replaceAll(context, c.friends)
        AlertPrefs.get(context).import(c.alerts)
        SecretThemes.restore(context, c.secretThemes)
        WeatherIconPacks.reload()
        AlertScheduler.sync(context)
    }
}
