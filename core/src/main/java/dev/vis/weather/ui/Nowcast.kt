package dev.vis.weather.ui

import dev.vis.weather.L
import dev.vis.weather.core.R
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Minute

/** The 15-minute steps from [from] (epoch seconds) on, about 3 hours. */
fun nextMinutes(f: Forecast, from: Long = f.current.time): List<Minute> = f.minutely.filter { it.time >= from - 900 }

/** When rain or snow starts or stops in the next 3 hours. Null when it stays dry, or without data. */
fun nowcastText(f: Forecast, fmt: Fmt, from: Long = f.current.time): String? {
    val mins = nextMinutes(f, from)
    if (mins.isEmpty()) return null
    val wet = { p: Double -> !p.isNaN() && p >= 0.1 }
    // What's measured right now only counts while it is right now.
    val rainingNow = wet(mins.first().precip) || (from - f.current.time < 900 && wet(f.current.precipitation))
    return if (rainingNow) {
        val stop = mins.indexOfFirst { !wet(it.precip) }
        if (stop > 0) L.s(R.string.m_nowcast_stop, fmt.time(mins[stop].time)) else L.s(R.string.m_nowcast_continue)
    } else {
        val start = mins.indexOfFirst { wet(it.precip) }
        if (start >= 0) L.s(R.string.m_nowcast_start, fmt.time(mins[start].time)) else null
    }
}
