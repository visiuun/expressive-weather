package dev.vis.weather.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("weather", Context.MODE_PRIVATE)
    private val cache = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private inline fun <reified T : Enum<T>> enumOf(key: String, default: T): T =
        sp.getString(key, null)?.let { v -> enumValues<T>().firstOrNull { it.name == v } } ?: default

    /**
     * A saved order of enum entries. Entries added in an update go right after the entry that
     * precedes them by default, so new cards/tiles appear in a sensible place.
     */
    private fun <E : Enum<E>> savedOrder(key: String, all: List<E>): List<E>? =
        sp.getString(key, null)?.split(',')?.mapNotNull { n -> all.firstOrNull { it.name == n } }?.distinct()
            ?.let { saved ->
                all.filter { it !in saved }.fold(saved) { order, e ->
                    val at = order.indexOf(all.getOrNull(e.ordinal - 1)) + 1
                    order.take(at) + e + order.drop(at)
                }
            }

    private fun <E : Enum<E>> savedSet(key: String, all: List<E>): Set<E>? =
        sp.getString(key, null)?.split(',')?.mapNotNull { n -> all.firstOrNull { it.name == n } }?.toSet()

    private fun loadSettings(): Settings {
        val d = Settings()
        return Settings(
            theme = enumOf("theme", d.theme),
            oled = sp.getBoolean("oled", d.oled),
            // 1.4 introduced the weather-reactive theme; the old "dynamic colour" switch isn't carried over so everyone sees it.
            colorSource = enumOf("color_source", d.colorSource),
            customSeed = sp.getInt("custom_seed", d.customSeed),
            paletteStyle = enumOf("palette_style", d.paletteStyle),
            secretTheme = sp.getString("secret_theme", null),
            fontStyle = enumOf("font_style_v2", d.fontStyle), // v2: Chunky became the default in 1.5
            fontEdges = enumOf("font_edges", d.fontEdges),
            readingFont = enumOf("reading_font", d.readingFont),
            customFont = sp.getString("custom_font", d.customFont) ?: d.customFont,
            heroBackground = sp.getBoolean("sky_backdrop", d.heroBackground),
            cardStyle = enumOf("card_style", d.cardStyle),
            monoIcons = sp.getBoolean("mono_icons", d.monoIcons),
            iconPack = sp.getString("icon_pack", d.iconPack) ?: d.iconPack,
            appIcon = enumOf("app_icon", d.appIcon),
            animations = sp.getBoolean("animations", d.animations),
            pauseOnBatterySaver = sp.getBoolean("pause_battery_saver", d.pauseOnBatterySaver),
            haptics = sp.getBoolean("haptics", d.haptics),
            hourlyStyle = enumOf("hourly_style", d.hourlyStyle),
            showWetBulb = sp.getBoolean("show_wet_bulb", d.showWetBulb),
            dailyDays = sp.getInt("daily_days", d.dailyDays).coerceIn(1, 16),
            cardOrder = savedOrder("card_order", HomeCard.entries) ?: d.cardOrder,
            hiddenCards = savedSet("hidden_cards", HomeCard.entries) ?: d.hiddenCards,
            tileOrder = savedOrder("tile_order", DetailTile.entries) ?: d.tileOrder,
            hiddenTiles = savedSet("hidden_tiles", DetailTile.entries) ?: d.hiddenTiles,
            mapAutoHide = sp.getBoolean("map_auto_hide", d.mapAutoHide),
            tempUnit = enumOf("temp", d.tempUnit),
            windUnit = enumOf("wind", d.windUnit),
            precipUnit = enumOf("precip", d.precipUnit),
            pressureUnit = enumOf("pressure", d.pressureUnit),
            distanceUnit = enumOf("distance", if (sp.getString("temp", null) == "F") DistanceUnit.MI else d.distanceUnit),
            use24h = sp.getBoolean("24h", d.use24h),
            forecastModel = sp.getString("forecast_model", d.forecastModel) ?: d.forecastModel,
            localCorrection = sp.getBoolean("local_correction", d.localCorrection),
            showDataSource = sp.getBoolean("show_source", d.showDataSource),
            widgetUpdateTime = sp.getBoolean("widget_update_time", d.widgetUpdateTime),
            widgetBlack = sp.getBoolean("widget_black", d.widgetBlack),
            autoUpdate = sp.getBoolean("auto_update", d.autoUpdate),
        )
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        _settings.value = s
        sp.edit {
            putString("theme", s.theme.name)
            putBoolean("oled", s.oled)
            putString("color_source", s.colorSource.name)
            remove("dynamic")
            putInt("custom_seed", s.customSeed)
            putString("palette_style", s.paletteStyle.name)
            putString("secret_theme", s.secretTheme)
            putString("font_style_v2", s.fontStyle.name)
            putString("font_edges", s.fontEdges.name)
            putString("reading_font", s.readingFont.name)
            putString("custom_font", s.customFont)
            putBoolean("sky_backdrop", s.heroBackground)
            remove("hero_bg")
            putString("card_style", s.cardStyle.name)
            putBoolean("mono_icons", s.monoIcons)
            putString("icon_pack", s.iconPack)
            putString("app_icon", s.appIcon.name)
            putBoolean("animations", s.animations)
            putBoolean("pause_battery_saver", s.pauseOnBatterySaver)
            putBoolean("haptics", s.haptics)
            putString("hourly_style", s.hourlyStyle.name)
            putBoolean("show_wet_bulb", s.showWetBulb)
            putInt("daily_days", s.dailyDays)
            putString("card_order", s.cardOrder.joinToString(",") { it.name })
            putString("hidden_cards", s.hiddenCards.joinToString(",") { it.name })
            putString("tile_order", s.tileOrder.joinToString(",") { it.name })
            putString("hidden_tiles", s.hiddenTiles.joinToString(",") { it.name })
            putBoolean("map_auto_hide", s.mapAutoHide)
            putString("temp", s.tempUnit.name)
            putString("wind", s.windUnit.name)
            putString("precip", s.precipUnit.name)
            putString("pressure", s.pressureUnit.name)
            putString("distance", s.distanceUnit.name)
            putBoolean("24h", s.use24h)
            putString("forecast_model", s.forecastModel)
            putBoolean("local_correction", s.localCorrection)
            putBoolean("show_source", s.showDataSource)
            putBoolean("widget_update_time", s.widgetUpdateTime)
            putBoolean("widget_black", s.widgetBlack)
            putBoolean("auto_update", s.autoUpdate)
        }
    }

    // ---- backup

    fun exportSettings(): JSONObject {
        updateSettings { it } // writes every setting, also those still at their default
        val all = sp.all
        return JSONObject().apply { SETTING_KEYS.forEach { k -> all[k]?.let { put(k, it) } } }
    }

    fun exportPlaces(): JSONArray = JSONArray().apply { places.forEach { put(it.toJson()) } }

    /**
     * Takes over the known settings in [o]. Unknown keys and values of the wrong type are skipped,
     * so a damaged or hand-edited file can't leave settings behind that the app fails to read.
     */
    fun importSettings(o: JSONObject) {
        val s = Settings()
        updateSettings { s }
        val defaults = sp.all
        sp.edit {
            SETTING_KEYS.forEach { k ->
                val v = o.opt(k) ?: return@forEach
                when (defaults[k]) {
                    is Boolean -> if (v is Boolean) putBoolean(k, v)
                    is Int -> if (v is Number) putInt(k, v.toInt())
                    else -> if (v is String) putString(k, v)
                }
            }
        }
        _settings.value = loadSettings()
    }

    var lastUpdateCheck: Long
        get() = sp.getLong("last_update_check", 0L)
        set(value) = sp.edit { putLong("last_update_check", value) }

    // ---- places

    var places: List<Place>
        get() = runCatching {
            JSONArray(sp.getString("places", "[]")).toPlaces()
        }.getOrDefault(emptyList())
        set(value) = sp.edit { putString("places", JSONArray().apply { value.forEach { put(it.toJson()) } }.toString()) }

    var currentPlace: Place?
        get() = sp.getString("current_place", null)?.let { runCatching { JSONObject(it).toPlace() }.getOrNull() }
        set(value) = sp.edit { putString("current_place", value?.toJson()?.toString()) }

    /** The [WeatherApi.NAMING] that [currentPlace] got its name from; 0 without a name. */
    var placeNaming: Int
        get() = sp.getInt("place_naming", 0)
        set(value) = sp.edit { putInt("place_naming", value) }

    /** "current" for device location, a place key for a saved place, or null if never chosen. */
    var selection: String?
        get() = sp.getString("selection", null)
        set(value) = sp.edit { putString("selection", value) }

    // ---- offline cache of the last successful response per place

    fun saveCache(key: String, forecast: String, air: String?, time: Long, marine: String? = null, metar: String? = null) = cache.edit {
        putString("f_$key", forecast)
        putString("a_$key", air)
        putLong("t_$key", time)
        putString("m_$key", marine)
        putString("o_$key", metar)
    }

    /** Marine and METAR JSON stored next to the forecast (either may be null). */
    fun loadExtras(key: String): Pair<String?, String?> = cache.getString("m_$key", null) to cache.getString("o_$key", null)

    fun loadCache(key: String): Triple<String, String?, Long>? {
        val f = cache.getString("f_$key", null) ?: return null
        return Triple(f, cache.getString("a_$key", null), cache.getLong("t_$key", 0L))
    }
}

/** Everything [Prefs.updateSettings] stores; the parts of the preferences that go into a backup. */
private val SETTING_KEYS = listOf(
    "theme", "oled", "color_source", "custom_seed", "palette_style", "secret_theme",
    "font_style_v2", "font_edges", "reading_font", "custom_font", "sky_backdrop", "card_style", "mono_icons",
    "icon_pack", "app_icon", "animations", "pause_battery_saver", "haptics", "hourly_style",
    "show_wet_bulb", "daily_days", "card_order", "hidden_cards", "tile_order", "hidden_tiles",
    "map_auto_hide", "temp", "wind", "precip", "pressure", "distance",
    "24h", "forecast_model", "local_correction", "show_source", "widget_update_time", "widget_black",
    "auto_update",
)

fun Place.toJson(): JSONObject = JSONObject().put("name", name).put("region", region).put("lat", lat).put("lon", lon)

/** Throws when the coordinates are missing or not on Earth. */
fun JSONObject.toPlace(): Place = Place(getString("name"), optString("region"), getDouble("lat"), getDouble("lon")).also {
    require(it.lat in -90.0..90.0 && it.lon in -180.0..180.0)
}

fun JSONArray.toPlaces(): List<Place> = (0 until length()).map { getJSONObject(it).toPlace() }
