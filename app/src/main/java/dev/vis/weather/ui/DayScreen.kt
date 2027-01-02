@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui

import androidx.compose.animation.AnimatedContent
import dev.vis.weather.ui.effects.rememberWeatherHaptics
import dev.vis.weather.ui.components.ScrubLine
import dev.vis.weather.ui.components.uvColor
import dev.vis.weather.ui.components.ScrubChart
import dev.vis.weather.data.PrecipUnit
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.core.R as CoreR
import dev.vis.weather.data.Astro
import dev.vis.weather.data.Day
import dev.vis.weather.data.Indices
import dev.vis.weather.data.Insights
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.Hour
import dev.vis.weather.data.Settings
import dev.vis.weather.data.Sky
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.components.AppCard
import dev.vis.weather.ui.components.LocalTileShape
import dev.vis.weather.ui.components.MoonPhase
import dev.vis.weather.ui.components.MorphingBlob
import dev.vis.weather.ui.components.SectionCard
import dev.vis.weather.ui.components.ShapeBadge
import dev.vis.weather.ui.components.WeatherIcon
import dev.vis.weather.ui.components.heroColors
import dev.vis.weather.ui.detail.snow
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val RainBlue = Color(0xFF4A9EFF)
private val WindTeal = Color(0xFF35C7B0)
private val UvAmber = Color(0xFFFFB627)

@Composable
fun DayScreen(
    forecast: Forecast,
    settings: Settings,
    index: Int,
    onSelectDay: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val fmt = remember(settings, forecast.zone) { Fmt(settings, forecast.zone) }
    val days = forecast.daily
    val i = index.coerceIn(0, days.lastIndex)
    val today = days.first().date

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.dt_back)) }
            Spacer(Modifier.width(10.dp))
            AnimatedContent(i, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "title") { di ->
                val d = days[di]
                Column {
                    Text(
                        when (d.date) {
                            today -> stringResource(R.string.dt_today)
                            today.plusDays(1) -> stringResource(R.string.dt_tomorrow)
                            else -> d.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                        },
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                    Text(
                        DateTimeFormatter.ofPattern(datePattern("d MMMM yyyy"), Locale.getDefault()).format(d.date),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        DayStrip(days, i, fmt, onSelectDay)
        val inSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val outSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        AnimatedContent(
            i,
            transitionSpec = { fadeIn(inSpec) togetherWith fadeOut(outSpec) },
            label = "day",
        ) { di ->
            DayContent(forecast, days[di], fmt)
        }
    }
}

@Composable
private fun DayStrip(days: List<Day>, selected: Int, fmt: Fmt, onSelect: (Int) -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(selected) { state.animateScrollToItem((selected - 1).coerceAtLeast(0)) }
    val today = days.first().date
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(days) { idx, d ->
            val sel = idx == selected
            val corner by animateDpAsState(if (sel) 22.dp else 32.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "c")
            val bg by animateColorAsState(
                if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.motionScheme.fastEffectsSpec(), label = "bg",
            )
            val fg = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            Surface(
                onClick = { onSelect(idx) },
                shape = RoundedCornerShape(corner),
                color = bg,
                contentColor = fg,
            ) {
                Column(
                    Modifier.width(64.dp).padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (d.date == today) stringResource(R.string.dt_today) else d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, androidx.compose.ui.platform.LocalConfiguration.current.locales[0]),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Text(d.date.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.75f))
                    Spacer(Modifier.height(6.dp))
                    WeatherIcon(d.code, true, Modifier.size(28.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(fmt.temp(d.max), style = MaterialTheme.typography.titleSmallEmphasized)
                    Text(fmt.temp(d.min), style = MaterialTheme.typography.labelMedium, color = fg.copy(alpha = 0.7f))
                }
            }
        }
    }
}

private fun avg(v: List<Double>): Double = v.filter { !it.isNaN() }.takeIf { it.isNotEmpty() }?.average() ?: Double.NaN
private fun minOf(v: List<Double>): Double = v.filter { !it.isNaN() }.minOrNull() ?: Double.NaN
private fun maxOf(v: List<Double>): Double = v.filter { !it.isNaN() }.maxOrNull() ?: Double.NaN

@Composable
private fun DayContent(f: Forecast, d: Day, fmt: Fmt) {
    val hours = remember(f, d) { f.hourlyAll.filter { fmt.localDate(it.time) == d.date } }
    var metric by rememberSaveable { mutableStateOf(DayMetric.TEMP) }
    val cs = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp,
            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val w = Modifier.widthIn(max = 720.dp).fillMaxWidth()

        item(key = "hero") { DayHero(d, hours, fmt, w) }

        if (hours.isNotEmpty()) {
            item(key = "graph") {
                Box(w) {
                    SectionCard(stringResource(R.string.dt_through_the_day), Icons.Rounded.Schedule, MaterialShapes.Cookie4Sided) {
                        DayChart(hours, fmt, metric, f.current.time) { metric = it }
                    }
                }
            }
        }

        item(key = "stats") { Box(w) { DayStats(f, d, hours, fmt) } }

        if (hours.isNotEmpty()) {
            item(key = "hhdr") {
                Row(w.padding(top = 6.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShapeBadge(Icons.Rounded.ViewTimeline, MaterialShapes.Pill, size = 32.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.dt_hour_by_hour), style = MaterialTheme.typography.titleMediumEmphasized)
                }
            }
            itemsIndexed(hours, key = { _, h -> "h${h.time}" }) { idx, h ->
                HourRow(h, fmt, idx, hours.size, w, highlight = h.time <= f.current.time && f.current.time < h.time + 3600)
            }
        }
        item(key = "src") {
            Text(
                stringResource(R.string.dt_hourly_source),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** What the day's chart can show. */
private enum class DayMetric(val label: Int) {
    TEMP(R.string.m_hourly_temp), RAIN(R.string.m_hourly_rain), WIND(R.string.m_hourly_wind), UV(R.string.m_hourly_uv), HUMIDITY(R.string.dt_humidity)
}

/** The whole day in one chart to slide over. The same hours are in the list below it. */
@Composable
private fun DayChart(hours: List<Hour>, fmt: Fmt, metric: DayMetric, now: Long, onMetric: (DayMetric) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberWeatherHaptics(fmt.s)
    val rain = fmt.s.precipUnit == PrecipUnit.IN
    fun num(v: Double) = if (v.isNaN()) "–" else v.roundToInt().toString()
    val feels = stringResource(R.string.dt_feels_like)
    val gusts = stringResource(CoreR.string.dt_gusts)
    val soft = cs.onSurfaceVariant
    val main = remember(hours, fmt, metric, cs) {
        when (metric) {
            DayMetric.TEMP -> ScrubLine(hours.map { fmt.tempValue(it.temp) }, cs.primary)
            DayMetric.RAIN -> hours.map { it.precip.let { v -> if (rain) v / 25.4 else v } }.let { v ->
                // A drizzle shouldn't fill the chart like a downpour would.
                ScrubLine(v, RainBlue, lo = 0.0, hi = maxOf(maxOf(v).takeIf { !it.isNaN() } ?: 0.0, if (rain) 0.1 else 2.0), bars = true)
            }
            DayMetric.WIND -> ScrubLine(hours.map { fmt.windValue(it.windSpeed) }, WindTeal, lo = 0.0)
            DayMetric.UV -> hours.map { it.uv }.let { v ->
                ScrubLine(v, UvAmber, lo = 0.0, hi = maxOf(maxOf(v).takeIf { !it.isNaN() } ?: 0.0, 8.0), bars = true, barColor = { uvColor(it) })
            }
            DayMetric.HUMIDITY -> ScrubLine(hours.map { it.humidity }, RainBlue, lo = 0.0, hi = 100.0)
        }
    }
    val second = remember(hours, fmt, metric, cs) {
        when (metric) {
            DayMetric.TEMP -> ScrubLine(hours.map { fmt.tempValue(it.feelsLike) }, soft)
            DayMetric.RAIN -> ScrubLine(hours.map { it.precipProb }, soft, lo = 0.0, hi = 100.0)
            DayMetric.WIND -> ScrubLine(hours.map { fmt.windValue(it.windGust) }, soft)
            else -> null
        }
    }
    val title = stringResource(metric.label)
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayMetric.entries.forEach { m ->
            FilterChip(selected = m == metric, onClick = { haptics.onTick(); onMetric(m) }, label = { Text(stringResource(m.label)) }, shape = CircleShape)
        }
    }
    Spacer(Modifier.height(10.dp))
    ScrubChart(
        name = title,
        count = hours.size,
        main = main,
        second = second,
        axis = { fmt.hour(hours[it].time) },
        time = { fmt.hour(hours[it].time) },
        readout = { i ->
            val h = hours[i]
            when (metric) {
                DayMetric.TEMP -> listOf(fmt.temp(h.temp), "$feels ${fmt.temp(h.feelsLike)}")
                DayMetric.RAIN -> listOf(fmt.precip(h.precip), if (h.precipProb.isNaN()) "" else L.s(R.string.dt_pct_chance, h.precipProb.roundToInt()))
                DayMetric.WIND -> listOf("${fmt.wind(h.windSpeed)} ${WeatherInfo.compass(h.windDir)}", "$gusts ${fmt.windNum(h.windGust)}")
                DayMetric.UV -> listOf(num(h.uv), if (h.uv.isNaN()) "" else WeatherInfo.uvLevel(h.uv))
                DayMetric.HUMIDITY -> listOf(fmt.pct(h.humidity))
            }
        },
        bound = { v ->
            when (metric) {
                DayMetric.TEMP -> "${num(v)}°"
                DayMetric.RAIN -> fmt.precip(if (rain) v * 25.4 else v)
                DayMetric.WIND -> "${num(v)} ${fmt.windUnit}"
                DayMetric.UV -> num(v)
                DayMetric.HUMIDITY -> "${num(v)}%"
            }
        },
        start = hours.indexOfLast { it.time <= now }.let { i -> if (i < 0 || i == hours.lastIndex) hours.size / 2 else i },
        haptics = haptics,
        icon = { hours[it].code to hours[it].isDay },
        key = hours.first().time,
        modifier = Modifier.padding(horizontal = 18.dp),
    )
}

@Composable
private fun DayHero(d: Day, hours: List<Hour>, fmt: Fmt, modifier: Modifier) {
    val sky = WeatherInfo.sky(d.code)
    val (blob, _) = heroColors(sky, true)
    val shapes = run {
        if (sky == Sky.CLEAR || sky == Sky.PARTLY) listOf(MaterialShapes.SoftBurst, MaterialShapes.Sunny, MaterialShapes.Cookie12Sided)
        else listOf(MaterialShapes.Cookie7Sided, MaterialShapes.Cookie9Sided, MaterialShapes.Clover8Leaf)
    }
    Column(modifier.padding(horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(WeatherInfo.describe(d.code), style = MaterialTheme.typography.titleLargeEmphasized)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        fmt.temp(d.max),
                        style = MaterialTheme.typography.displayLargeEmphasized.copy(fontSize = 84.sp, lineHeight = 88.sp, letterSpacing = (-3).sp),
                    )
                    Text(
                        " / ${fmt.temp(d.min)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }
                Text(
                    stringResource(R.string.dt_feels_like_range, fmt.temp(d.feelsMax), fmt.temp(d.feelsMin)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                MorphingBlob(shapes, blob, Modifier.matchParentSize())
                WeatherIcon(d.code, true, Modifier.size(88.dp), animated = true)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(daySummary(d, hours, fmt), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun daySummary(d: Day, hours: List<Hour>, fmt: Fmt): String {
    val parts = mutableListOf<String>()
    val wet = hours.filter { !it.precipProb.isNaN() && it.precipProb >= 40 }
    if (wet.isNotEmpty()) {
        val from = fmt.hour(wet.first().time)
        val to = fmt.hour(wet.last().time + 3600)
        parts += if (!d.precipSum.isNaN() && d.precipSum > 0) L.s(R.string.dt_day_precip_likely_total, from, to, fmt.precip(d.precipSum))
        else L.s(R.string.dt_day_precip_likely, from, to)
    } else if (!d.precipProbMax.isNaN() && d.precipProbMax < 20) {
        parts += L.s(R.string.dt_day_dry)
    }
    val warmest = hours.filter { !it.temp.isNaN() }.maxByOrNull { it.temp }
    val coldest = hours.filter { !it.temp.isNaN() }.minByOrNull { it.temp }
    if (warmest != null && coldest != null) {
        parts += L.s(R.string.dt_day_warmest, fmt.hour(warmest.time), fmt.hour(coldest.time))
    }
    if (!d.windMax.isNaN()) {
        parts += if (!d.gustMax.isNaN() && d.gustMax > d.windMax) L.s(R.string.dt_day_wind_gusts, fmt.wind(d.windMax), WeatherInfo.compass(d.windDir), fmt.wind(d.gustMax))
        else L.s(R.string.dt_day_wind, fmt.wind(d.windMax), WeatherInfo.compass(d.windDir))
    }
    return parts.joinToString(" ")
}

// ---- stats grid

private val Big = 32.dp
private val Small = 10.dp

@Composable
private fun Pair2(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CompositionLocalProvider(LocalTileShape provides RoundedCornerShape(Big, Small, Small, Big)) { left(Modifier.weight(1f).fillMaxHeight()) }
        CompositionLocalProvider(LocalTileShape provides RoundedCornerShape(Small, Big, Big, Small)) { right(Modifier.weight(1f).fillMaxHeight()) }
    }
}

@Composable
private fun Stat(
    title: String,
    icon: ImageVector,
    shape: RoundedPolygon,
    value: String,
    unit: String,
    caption: String,
    modifier: Modifier,
) {
    AppCard(modifier.heightIn(min = 132.dp), shape = LocalTileShape.current) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShapeBadge(icon, shape, size = 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MaterialTheme.typography.headlineLargeEmphasized, maxLines = 1)
                if (unit.isNotEmpty()) {
                    Text(
                        unit,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                    )
                }
            }
            if (caption.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun split(s: String): Pair<String, String> = s.substringBefore(' ') to s.substringAfter(' ', "")

@Composable
private fun DayStats(f: Forecast, d: Day, hours: List<Hour>, fmt: Fmt) {
    val hum = hours.map { it.humidity }
    val dew = hours.map { it.dewPoint }
    val pres = hours.map { it.pressure }
    val vis = hours.map { it.visibility }
    val cloud = hours.map { it.cloudCover }
    val dash = "–"

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Pair2(
            {
                val (v, u) = split(fmt.precip(d.precipSum))
                Stat(
                    stringResource(R.string.dt_precipitation), Icons.Rounded.Grain, MaterialShapes.Clover8Leaf, v, u,
                    listOfNotNull(
                        d.precipProbMax.takeIf { !it.isNaN() }?.let { stringResource(R.string.dt_pct_chance, it.roundToInt()) },
                        d.precipHours.takeIf { !it.isNaN() && it > 0 }?.let { stringResource(R.string.dt_hours_of_rain, it.roundToInt()) },
                        d.snowfallSum.takeIf { !it.isNaN() && it >= 0.1 }?.let { stringResource(R.string.dt_amount_of_snow, fmt.snow(it)) },
                    ).joinToString(" · "),
                    it,
                )
            },
            {
                Stat(
                    stringResource(R.string.dt_wind), Icons.Rounded.Air, MaterialShapes.Cookie6Sided, fmt.windNum(d.windMax), fmt.windUnit,
                    if (!d.gustMax.isNaN() && d.gustMax > d.windMax)
                        stringResource(R.string.dt_day_wind_caption_gusts, fmt.wind(d.gustMax), WeatherInfo.compass(d.windDir), WeatherInfo.beaufort(d.windMax))
                    else stringResource(R.string.dt_day_wind_caption, WeatherInfo.compass(d.windDir), WeatherInfo.beaufort(d.windMax)),
                    it,
                )
            },
        )
        Pair2(
            {
                val uw = remember(f, d) { Indices.uvWindow(f, d.date) }
                Stat(
                    stringResource(R.string.dt_uv_max), Icons.Rounded.WbSunny, MaterialShapes.Sunny,
                    if (d.uvMax.isNaN()) dash else d.uvMax.roundToInt().toString(), "",
                    when {
                        uw == null -> stringResource(R.string.dt_day_uv_caption, WeatherInfo.uvLevel(d.uvMax), WeatherInfo.uvAdvice(d.uvMax))
                        uw.start == 0L -> stringResource(R.string.dt_day_uv_caption_peak, WeatherInfo.uvLevel(d.uvMax), fmt.time(uw.peakTime), WeatherInfo.uvAdvice(d.uvMax))
                        else -> stringResource(R.string.dt_day_uv_caption_protect, WeatherInfo.uvLevel(d.uvMax), fmt.time(uw.peakTime), fmt.time(uw.start), fmt.time(uw.end))
                    },
                    it,
                )
            },
            {
                val (v, u) = split(fmt.duration(d.sunshine))
                Stat(
                    stringResource(R.string.dt_sunshine), Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst, v, u,
                    if (!d.daylight.isNaN() && !d.sunshine.isNaN() && d.daylight > 0)
                        stringResource(R.string.dt_day_sunshine_pct, (d.sunshine / d.daylight * 100).roundToInt(), fmt.duration(d.daylight)) else "",
                    it,
                )
            },
        )
        Pair2(
            {
                val a = avg(hum)
                Stat(
                    stringResource(R.string.dt_humidity), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided,
                    if (a.isNaN()) dash else a.roundToInt().toString(), "%",
                    stringResource(R.string.dt_range, fmt.pct(minOf(hum)), fmt.pct(maxOf(hum))),
                    it,
                )
            },
            {
                val a = avg(dew)
                val hd = remember(f, d) { Insights.humidityDay(f, d.date) }
                Stat(
                    stringResource(R.string.dt_dew_point), Icons.Rounded.DeviceThermostat, MaterialShapes.Arch, fmt.temp(a), "",
                    hd?.first ?: Indices.humidityComfort(a, avg(hum)).label,
                    it,
                )
            },
        )
        Pair2(
            {
                Stat(
                    stringResource(R.string.dt_pressure), Icons.Rounded.Compress, MaterialShapes.Gem, fmt.pressureNum(avg(pres)), fmt.pressureUnit,
                    stringResource(R.string.dt_range, fmt.pressureNum(minOf(pres)), fmt.pressureNum(maxOf(pres))),
                    it,
                )
            },
            {
                val m = minOf(vis)
                Stat(
                    stringResource(R.string.dt_visibility), Icons.Rounded.Visibility, MaterialShapes.Oval, fmt.distanceNum(m), fmt.distanceUnit,
                    stringResource(R.string.dt_lowest_of_day, WeatherInfo.visibilityLevel(m)),
                    it,
                )
            },
        )
        Pair2(
            {
                val a = avg(cloud)
                Stat(
                    stringResource(R.string.dt_cloud_cover), Icons.Rounded.Cloud, MaterialShapes.Bun,
                    if (a.isNaN()) dash else a.roundToInt().toString(), "%",
                    stringResource(R.string.dt_average_over_day),
                    it,
                )
            },
            {
                Stat(
                    stringResource(R.string.dt_feels_like), Icons.Rounded.Thermostat, MaterialShapes.Cookie4Sided,
                    "${fmt.temp(d.feelsMin)} – ${fmt.temp(d.feelsMax)}", "",
                    when {
                        d.feelsMax.isNaN() || d.max.isNaN() -> ""
                        d.feelsMax - d.max > 2 -> stringResource(R.string.dt_feels_warmer_afternoon, fmt.temp(d.max))
                        d.feelsMin - d.min < -2 -> stringResource(R.string.dt_feels_colder_coldest, fmt.temp(d.min))
                        else -> stringResource(R.string.dt_feels_close_actual, fmt.temp(d.min), fmt.temp(d.max))
                    },
                    it,
                )
            },
        )
        Pair2(
            {
                val peak = hours.maxByOrNull { h -> Indices.fireIndex(h).let { v -> if (v.isNaN()) -1.0 else v } }
                val v = peak?.let { h -> Indices.fireIndex(h) } ?: Double.NaN
                val b = Indices.fireBand(v)
                Stat(
                    stringResource(R.string.dt_fire_weather), Icons.Rounded.LocalFireDepartment, MaterialShapes.SoftBurst,
                    if (v.isNaN()) dash else v.roundToInt().toString(), "",
                    if (peak == null || v.isNaN()) "" else stringResource(R.string.dt_fire_peak, b.label, fmt.hour(peak.time)),
                    it,
                )
            },
            {
                val peak = hours.filter { h -> !h.wetBulb.isNaN() }.maxByOrNull { h -> h.wetBulb }
                val b = Indices.coolingComfort(peak?.wetBulb ?: Double.NaN, d.max)
                Stat(
                    stringResource(R.string.dt_cooling_comfort), Icons.Rounded.WaterDrop, MaterialShapes.Cookie7Sided,
                    fmt.temp(peak?.wetBulb ?: Double.NaN), "",
                    if (peak == null) "" else stringResource(R.string.dt_wetbulb_peak, b.label, fmt.hour(peak.time)),
                    it,
                )
            },
        )
        Spacer(Modifier.height(8.dp))
        SunMoon(f, d, fmt)
    }
}

@Composable
private fun SunMoon(f: Forecast, d: Day, fmt: Fmt) {
    val lon = if (f.longitude.isNaN()) 0.0 else f.longitude
    val sun = remember(f, d) { Astro.sunDay(d.date, f.latitude, lon) }
    val moon = remember(f, d) { Astro.moonState(d.date.atTime(21, 0).atZone(f.zone).toEpochSecond(), f.latitude, lon) }
    val moonDay = remember(f, d) { Astro.moonDay(d.date, f.zone, f.latitude, lon) }
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShapeBadge(Icons.Rounded.WbTwilight, MaterialShapes.SoftBurst, size = 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.dt_sun_and_moon), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dt_sunrise), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt.time(d.sunrise), style = MaterialTheme.typography.titleLargeEmphasized)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.dt_daylight), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt.duration(d.daylight), style = MaterialTheme.typography.titleMedium)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.dt_sunset), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt.time(d.sunset), style = MaterialTheme.typography.titleLargeEmphasized)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.dt_sun_line, fmt.time(sun.firstLight), fmt.time(sun.lastLight), sun.noonElevation.roundToInt(), fmt.time(sun.solarNoon)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoonPhase(moon.phase, southern = f.latitude < 0, modifier = Modifier.size(56.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(moon.name, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        stringResource(R.string.dt_pct_illuminated, (moon.illumination * 100).roundToInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(R.string.dt_moon_rise, if (moonDay.rise != 0L) fmt.time(moonDay.rise) else "–"),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        stringResource(R.string.dt_moon_set, if (moonDay.set != 0L) fmt.time(moonDay.set) else "–"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Rounded.DarkMode, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---- hour list

@Composable
private fun HourRow(h: Hour, fmt: Fmt, index: Int, count: Int, modifier: Modifier, highlight: Boolean) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = segmentShape(index, count),
        color = if (highlight) cs.secondaryContainer else cs.surfaceContainerLow,
        contentColor = if (highlight) cs.onSecondaryContainer else cs.onSurface,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                fmt.hour(h.time),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.width(56.dp),
                maxLines = 1,
            )
            WeatherIcon(h.code, h.isDay, Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    WeatherInfo.describe(h.code, h.isDay),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        !h.snowfall.isNaN() && h.snowfall >= 0.1 ->
                            stringResource(R.string.dt_hour_line_snow, fmt.wind(h.windSpeed), WeatherInfo.compass(h.windDir), fmt.pct(h.humidity), fmt.snow(h.snowfall))
                        !h.precip.isNaN() && h.precip >= 0.1 ->
                            stringResource(R.string.dt_hour_line_precip, fmt.wind(h.windSpeed), WeatherInfo.compass(h.windDir), fmt.pct(h.humidity), fmt.precip(h.precip))
                        else -> stringResource(R.string.dt_hour_line, fmt.wind(h.windSpeed), WeatherInfo.compass(h.windDir), fmt.pct(h.humidity))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                if (!h.precipProb.isNaN() && h.precipProb >= 5) "${h.precipProb.roundToInt()}%" else "",
                style = MaterialTheme.typography.labelMedium,
                color = RainBlue,
                modifier = Modifier.width(40.dp),
            )
            Text(fmt.temp(h.temp), style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.width(40.dp))
        }
    }
}
