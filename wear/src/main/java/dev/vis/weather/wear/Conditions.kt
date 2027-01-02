package dev.vis.weather.wear

import androidx.annotation.DrawableRes
import dev.vis.weather.data.Day
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Hour
import dev.vis.weather.data.Sky
import dev.vis.weather.data.WeatherInfo

/**
 * What the watch shows right now. The cached "current" block goes stale, so after an hour the
 * hourly entry for this hour is used instead (as the phone's launcher icon does).
 */
data class Conditions(
    val temp: Double,
    val feelsLike: Double,
    val code: Int,
    val isDay: Boolean,
    val high: Double,
    val low: Double,
    val windKmh: Double,
    val windDir: Double,
    val humidity: Double,
    val precipChance: Double,
    val uv: Double,
    val windGust: Double,
    val pressure: Double,
) {
    val sky: Sky get() = WeatherInfo.sky(code)

    companion object {
        fun of(f: Forecast, nowSec: Long = System.currentTimeMillis() / 1000): Conditions {
            val c = f.current
            val hour = f.hourlyAll.lastOrNull { it.time <= nowSec } ?: f.hourlyAll.firstOrNull()
            val stale = nowSec - c.time >= 3600 && hour != null
            val today = f.daily.firstOrNull { it.date == java.time.Instant.ofEpochSecond(nowSec).atZone(f.zone).toLocalDate() }
                ?: f.today
            val chance = f.upcoming.take(12).maxOfOrNull { it.precipProb } ?: Double.NaN
            return if (stale && hour != null) Conditions(
                hour.temp, hour.feelsLike, hour.code, hour.isDay, today?.max ?: Double.NaN, today?.min ?: Double.NaN,
                hour.windSpeed, hour.windDir, hour.humidity, chance, hour.uv, hour.windGust, hour.pressure,
            ) else Conditions(
                c.temp, c.feelsLike, c.code, c.isDay, today?.max ?: Double.NaN, today?.min ?: Double.NaN,
                c.windSpeed, c.windDir, c.humidity, chance, c.uv, c.windGust, c.pressure,
            )
        }
    }
}

/** The chance of rain, in percent, from which it's worth showing. */
const val RAIN_MATTERS = 20

/** The hours from the current one on, at most [count]. */
fun nextHours(f: Forecast, nowSec: Long, count: Int): List<Hour> =
    f.hourlyAll.filter { it.time > nowSec - 3600 }.take(count)

/** Today and the days after it, at most [count]. */
fun nextDays(f: Forecast, nowSec: Long, count: Int): List<Day> {
    val today = java.time.Instant.ofEpochSecond(nowSec).atZone(f.zone).toLocalDate()
    return f.daily.filter { !it.date.isBefore(today) }.take(count)
}

/** The phone app's weather icons: a gradient background, a colour foreground and a one-colour glyph for Tiles. */
class WeatherArt(@param:DrawableRes val background: Int, @param:DrawableRes val foreground: Int, @param:DrawableRes val mono: Int)

fun weatherArt(sky: Sky, isDay: Boolean): WeatherArt = when (sky) {
    Sky.CLEAR -> if (isDay) WeatherArt(R.drawable.ic_launcher_bg_sunny, R.drawable.ic_launcher_fg_sunny, R.drawable.ic_glyph_sunny)
    else WeatherArt(R.drawable.ic_launcher_bg_clear_night, R.drawable.ic_launcher_fg_clear_night, R.drawable.ic_glyph_clear_night)
    Sky.PARTLY -> if (isDay) WeatherArt(R.drawable.ic_launcher_bg_partly, R.drawable.ic_launcher_fg_partly, R.drawable.ic_glyph_partly)
    else WeatherArt(R.drawable.ic_launcher_bg_partly_night, R.drawable.ic_launcher_fg_partly_night, R.drawable.ic_glyph_partly_night)
    Sky.CLOUDY -> WeatherArt(R.drawable.ic_launcher_bg_cloudy, R.drawable.ic_launcher_fg_cloudy, R.drawable.ic_glyph_cloudy)
    Sky.FOG -> WeatherArt(R.drawable.ic_launcher_bg_foggy, R.drawable.ic_launcher_fg_foggy, R.drawable.ic_glyph_foggy)
    Sky.DRIZZLE, Sky.RAIN, Sky.FREEZING -> WeatherArt(R.drawable.ic_launcher_bg_rainy, R.drawable.ic_launcher_fg_rainy, R.drawable.ic_glyph_rainy)
    Sky.SNOW -> WeatherArt(R.drawable.ic_launcher_bg_snowy, R.drawable.ic_launcher_fg_snowy, R.drawable.ic_glyph_snowy)
    Sky.THUNDER -> WeatherArt(R.drawable.ic_launcher_bg_stormy, R.drawable.ic_launcher_fg_stormy, R.drawable.ic_glyph_stormy)
}
