package dev.vis.weather.wear

import dev.vis.weather.data.Current
import dev.vis.weather.data.Day
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Hour
import dev.vis.weather.data.Place
import java.time.Instant
import java.time.ZoneId

/** Fixed time for every screenshot: 14:05 local time on 20 December 2026. */
val ZONE: ZoneId = ZoneId.of("Europe/Brussels")
val NOW: Long = Instant.parse("2026-12-20T13:05:00Z").epochSecond

fun fakeForecast(
    temp: Double = 12.0,
    code: Int = 0,
    isDay: Boolean = true,
    high: Double = 14.0,
    low: Double = 3.0,
    wind: Double = 22.0,
    humidity: Double = 59.0,
    rain: Double = 40.0,
    uv: Double = 2.0,
): Forecast {
    val current = Current(
        time = NOW - 300, temp = temp, feelsLike = temp - 3, humidity = humidity, dewPoint = 4.0,
        precipitation = 0.0, code = code, isDay = isDay, cloudCover = 20.0, pressure = 1016.0,
        windSpeed = wind, windDir = 200.0, windGust = wind * 1.6, visibility = 24000.0, uv = uv,
    )
    val hours = (-24 until 48).map { i ->
        Hour(
            time = NOW - NOW % 3600 + i * 3600L, temp = temp, feelsLike = temp - 3, humidity = humidity, dewPoint = 4.0,
            precipProb = if (i in 3..6) rain else 5.0, precip = 0.0, code = code, isDay = isDay,
            windSpeed = wind, windDir = 200.0, windGust = wind * 1.6, uv = uv, pressure = 1016.0,
            visibility = 24000.0, cloudCover = 20.0,
        )
    }
    val today = Instant.ofEpochSecond(NOW).atZone(ZONE).toLocalDate()
    val days = (0 until 7).map { d ->
        Day(
            date = today.plusDays(d.toLong()), code = code, max = high, min = low, feelsMax = high - 2, feelsMin = low - 3,
            sunrise = NOW - 5 * 3600, sunset = NOW + 3 * 3600, daylight = 8 * 3600.0, sunshine = 4 * 3600.0, uvMax = uv,
            precipSum = 1.2, precipHours = 2.0, precipProbMax = rain, windMax = wind, gustMax = wind * 1.6, windDir = 200.0,
        )
    }
    return Forecast(
        zone = ZONE, latitude = 51.05, longitude = 3.72, elevation = 10.0, current = current,
        hourlyAll = hours, daily = days, minutely = emptyList(), air = null, fetchedAt = (NOW - 300) * 1000,
    )
}

val GHENT = Place("Ghent", "East Flanders, Belgium", 51.05, 3.72)

/** One of the longest place names there is, to check that the header wraps instead of clipping. */
val LONG_PLACE = Place("Llanfairpwllgwyngyllgogerychwyrndrobwllllantysiliogogogoch", "Wales, United Kingdom", 53.22, -4.2)
