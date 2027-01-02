package dev.vis.weather.wear

import dev.vis.weather.data.Current
import dev.vis.weather.data.Day
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Hour
import dev.vis.weather.data.Minute
import dev.vis.weather.data.Place
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.flow.flowOf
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
    /** Rain for every 15 minutes from now on. */
    minutes: List<Double> = emptyList(),
): Forecast {
    val current = Current(
        time = NOW - 300, temp = temp, feelsLike = temp - 3, humidity = humidity, dewPoint = 4.0,
        precipitation = 0.0, code = code, isDay = isDay, cloudCover = 20.0, pressure = 1016.0,
        windSpeed = wind, windDir = 200.0, windGust = wind * 1.6, visibility = 24000.0, uv = uv,
    )
    val hours = (-24 until 48).map { i ->
        Hour(
            time = NOW - NOW % 3600 + i * 3600L, temp = temp + HOUR_SHAPE[(i + 24) % 24], feelsLike = temp - 3, humidity = humidity, dewPoint = 4.0,
            precipProb = if (i in 3..6) rain else 5.0, precip = 0.0,
            code = if (i in 3..6 && rain >= 40) (if (code >= 71) code else 61) else if (i in 1..2) maxOf(code, 2) else code,
            isDay = if (i <= 3) isDay else (i + 13) % 24 in 7..16,
            windSpeed = wind, windDir = 200.0, windGust = wind * 1.6, uv = uv, pressure = 1016.0 - i * 0.6,
            visibility = 24000.0, cloudCover = 20.0,
        )
    }
    val today = Instant.ofEpochSecond(NOW).atZone(ZONE).toLocalDate()
    val days = (0 until 7).map { d ->
        Day(
            date = today.plusDays(d.toLong()), code = DAY_CODES[d].takeIf { d > 0 && code < 71 } ?: code,
            max = high + DAY_SHAPE[d], min = low + DAY_SHAPE[d] / 2, feelsMax = high - 2, feelsMin = low - 3,
            sunrise = NOW - 5 * 3600, sunset = NOW + 3 * 3600, daylight = 8 * 3600.0, sunshine = 4 * 3600.0, uvMax = uv,
            precipSum = 1.2, precipHours = 2.0, precipProbMax = if (d == 0) rain else DAY_RAIN[d], windMax = wind, gustMax = wind * 1.6, windDir = 200.0,
        )
    }
    return Forecast(
        zone = ZONE, latitude = 51.05, longitude = 3.72, elevation = 10.0, current = current,
        hourlyAll = hours, daily = days, minutely = minutes.mapIndexed { i, mm -> Minute(NOW - NOW % 900 + i * 900L, mm) }, air = null, fetchedAt = (NOW - 300) * 1000,
    )
}

/** Temperature change over the next hours and days, so the rows aren't all the same. */
private val HOUR_SHAPE = doubleArrayOf(0.0, 0.4, 0.6, 0.3, -0.5, -1.4, -2.3, -3.0, -3.6, -4.1, -4.5, -4.8, -5.0, -5.2, -5.3, -5.4, -5.2, -4.6, -3.5, -2.2, -1.0, -0.2, 0.2, 0.1)
private val DAY_SHAPE = doubleArrayOf(0.0, -1.0, 2.0, 4.0, 3.0, -2.0, -3.0)
private val DAY_CODES = intArrayOf(0, 3, 61, 1, 0, 80, 95)
private val DAY_RAIN = doubleArrayOf(0.0, 15.0, 85.0, 10.0, 0.0, 60.0, 70.0)

val GHENT = Place("Ghent", "East Flanders, Belgium", 51.05, 3.72)

/** One of the longest place names there is, to check that the header wraps instead of clipping. */
val LONG_PLACE = Place("Llanfairpwllgwyngyllgogerychwyrndrobwllllantysiliogogogoch", "Wales, United Kingdom", 53.22, -4.2)

/** A light map with a road and one shower, so the tests don't need the internet. */
fun fakeRadar(): RadarSource {
    fun picture(draw: (Canvas, Paint) -> Unit) = createBitmap(RainViewer.WIDTH, RainViewer.HEIGHT).also { draw(Canvas(it), Paint(Paint.ANTI_ALIAS_FLAG)) }
    val map = picture { c, p ->
        c.drawColor(Color.rgb(242, 239, 233))
        p.color = Color.rgb(170, 211, 223)
        c.drawRect(0f, 0f, 140f, 110f, p)
        p.color = Color.rgb(230, 120, 140)
        p.strokeWidth = 5f
        c.drawLine(0f, 260f, 400f, 60f, p)
    }
    val rain = picture { c, p ->
        p.color = Color.argb(200, 0, 160, 220)
        c.drawOval(60f, 60f, 230f, 190f, p)
        p.color = Color.argb(220, 255, 220, 0)
        c.drawOval(110f, 95f, 180f, 150f, p)
    }
    return RadarSource { _, _ -> flowOf(Radar(map, listOf(Radar.Frame(NOW - 300, rain)))) }
}
