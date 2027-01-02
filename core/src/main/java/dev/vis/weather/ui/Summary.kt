package dev.vis.weather.ui

import dev.vis.weather.L
import dev.vis.weather.core.R
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Sky
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.inSentence

/**
 * The weather in a few plain sentences: the next rain, today, tomorrow and strong gusts.
 * [nowSec] and [code] are the time and the weather to tell it for, when the forecast is older than an hour.
 */
fun summary(f: Forecast, fmt: Fmt, nowSec: Long = f.current.time, code: Int = f.current.code): String {
    val parts = mutableListOf<String>()
    val date = fmt.localDate(nowSec)
    val days = f.daily.dropWhile { it.date < date }
    val today = days.firstOrNull()
    val tomorrow = days.getOrNull(1)
    val upcoming = f.hourlyAll.filter { it.time > nowSec - 3600 }.take(48)
    // Next notable precipitation in the next 12 hours
    val wetHour = upcoming.drop(1).take(12).firstOrNull { !it.precipProb.isNaN() && it.precipProb >= 50 }
    if (wetHour != null && WeatherInfo.sky(code) !in setOf(Sky.RAIN, Sky.DRIZZLE)) {
        val likely = when (WeatherInfo.sky(wetHour.code)) {
            Sky.SNOW -> R.string.m_summary_snow_likely
            Sky.THUNDER -> R.string.m_summary_thunder_likely
            else -> R.string.m_summary_rain_likely
        }
        parts += L.s(likely, fmt.hour(wetHour.time))
    }
    if (today != null) {
        val later = WeatherInfo.describe(today.code).inSentence()
        parts += L.s(R.string.m_summary_today, later, fmt.temp(today.max))
    }
    if (today != null && tomorrow != null && !today.max.isNaN() && !tomorrow.max.isNaN()) {
        val d = tomorrow.max - today.max
        parts += when {
            d >= 3 -> L.s(R.string.m_summary_warmer, fmt.temp(tomorrow.max))
            d <= -3 -> L.s(R.string.m_summary_cooler, fmt.temp(tomorrow.max))
            else -> L.s(R.string.m_summary_similar)
        }
    }
    val gust = upcoming.take(12).maxOfOrNull { if (it.windGust.isNaN()) 0.0 else it.windGust } ?: 0.0
    if (gust >= 50) parts += L.s(R.string.m_summary_gusts, fmt.wind(gust))
    return parts.joinToString(" ")
}
