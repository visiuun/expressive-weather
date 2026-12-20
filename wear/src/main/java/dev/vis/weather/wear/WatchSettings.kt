package dev.vis.weather.wear

import android.content.Context
import android.text.format.DateFormat
import dev.vis.weather.data.DistanceUnit
import dev.vis.weather.data.PrecipUnit
import dev.vis.weather.data.Prefs
import dev.vis.weather.data.PressureUnit
import dev.vis.weather.data.Settings
import dev.vis.weather.data.TempUnit
import dev.vis.weather.data.WindUnit
import java.util.Locale

/**
 * The watch has no settings screen of its own (yet): units start from the region, can be switched
 * between metric and imperial in the app, and the clock follows the watch's 12/24-hour setting.
 */
object WatchSettings {
    private val IMPERIAL_REGIONS = setOf("US", "LR", "MM")

    fun sync(context: Context) {
        val prefs = Prefs(context)
        val firstRun = !context.getSharedPreferences("weather", Context.MODE_PRIVATE).contains("temp")
        val h24 = DateFormat.is24HourFormat(context)
        if (!firstRun && prefs.settings.value.use24h == h24) return
        prefs.updateSettings { s ->
            val units = if (firstRun) withUnits(s, Locale.getDefault().country in IMPERIAL_REGIONS) else s
            units.copy(use24h = h24)
        }
    }

    fun isImperial(s: Settings): Boolean = s.tempUnit == TempUnit.F

    fun withUnits(s: Settings, imperial: Boolean): Settings = s.copy(
        tempUnit = if (imperial) TempUnit.F else TempUnit.C,
        windUnit = if (imperial) WindUnit.MPH else WindUnit.KMH,
        precipUnit = if (imperial) PrecipUnit.IN else PrecipUnit.MM,
        pressureUnit = if (imperial) PressureUnit.INHG else PressureUnit.HPA,
        distanceUnit = if (imperial) DistanceUnit.MI else DistanceUnit.KM,
    )
}
