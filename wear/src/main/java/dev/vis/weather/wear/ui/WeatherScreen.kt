package dev.vis.weather.wear.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.compose.foundation.layout.PaddingValues
import dev.vis.weather.alerts.Warning
import dev.vis.weather.data.Day
import dev.vis.weather.data.ForecastModels
import dev.vis.weather.data.Indices
import dev.vis.weather.data.Hour
import dev.vis.weather.wear.nextDays
import dev.vis.weather.wear.nextHours
import java.time.LocalDate
import dev.vis.weather.core.R as CoreR
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.ui.nextMinutes
import dev.vis.weather.ui.nowcastText
import dev.vis.weather.ui.summary
import dev.vis.weather.wear.RadarSource
import dev.vis.weather.wear.RainViewer
import dev.vis.weather.wear.Conditions
import dev.vis.weather.wear.R
import dev.vis.weather.wear.RAIN_MATTERS
import dev.vis.weather.wear.WatchSettings
import dev.vis.weather.wear.WeatherUiState
import dev.vis.weather.wear.weatherArt

/**
 * The watch app: one scrolling screen with the current conditions, the next hours and days.
 *
 * Round screens clip anything near the edge, so nothing here is positioned by hand:
 * [ScreenScaffold] gives the list the Material padding for the screen size (a percentage of it,
 * so it scales from 192 dp to 240+ dp watches), the [EdgeButton] reserves its own space at the
 * bottom, and every card morphs narrower as it scrolls towards the top or bottom edge.
 * The screenshot tests render this on small and large round watches and fail if anything is
 * drawn outside the circle.
 */
@Composable
fun WeatherApp(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onAllowLocation: () -> Unit,
    onImperial: (Boolean) -> Unit,
    onModel: (String) -> Unit,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    nowSec: Long = System.currentTimeMillis() / 1000,
    radar: RadarSource = RainViewer,
) {
    val look = when (state) {
        is WeatherUiState.Ready -> Conditions.of(state.forecast, nowSec).let { Look.of(it.sky, it.isDay) }
        else -> Look.PARTLY_DAY
    }
    WeatherWearTheme(look) {
        AppScaffold {
            when (state) {
                WeatherUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                WeatherUiState.NeedsPermission -> MessageScreen(
                    icon = Icons.Rounded.NearMe,
                    text = stringResource(R.string.wr_location_needed),
                    action = stringResource(R.string.wr_allow),
                    onAction = onAllowLocation,
                    listState = listState,
                )
                WeatherUiState.NoLocation -> MessageScreen(
                    icon = Icons.Rounded.LocationOff,
                    text = stringResource(R.string.wr_no_location),
                    action = stringResource(R.string.wr_retry),
                    onAction = onRefresh,
                    listState = listState,
                )
                is WeatherUiState.Ready -> WeatherList(state, nowSec, onRefresh, onImperial, onModel, listState, radar)
            }
        }
    }
}

@Composable
private fun WeatherList(
    state: WeatherUiState.Ready,
    nowSec: Long,
    onRefresh: () -> Unit,
    onImperial: (Boolean) -> Unit,
    onModel: (String) -> Unit,
    listState: TransformingLazyColumnState,
    radar: RadarSource,
) {
    val f = state.forecast
    val fmt = Fmt(state.settings, f.zone)
    val now = Conditions.of(f, nowSec)
    val spec = rememberTransformationSpec()
    val hours = nextHours(f, nowSec, 12)
    val today = fmt.localDate(nowSec)
    val days = nextDays(f, nowSec, 7)
    val minutes = nextMinutes(f, nowSec)
    val trend = Indices.pressureTrend(f, nowSec)
    val pressures = pressureAround(f, nowSec)
    val warnings = state.warnings.filter { it.expires == 0L || it.expires > nowSec }
    val model = ForecastModels.byId(state.settings.forecastModel)
    var openWarning by remember { mutableStateOf<Warning?>(null) }
    var pickModel by remember { mutableStateOf(false) }
    val stats = listOf(
        Stat(Icons.Rounded.Thermostat, stringResource(CoreR.string.m_metric_feels), fmt.temp(now.feelsLike)),
        Stat(Icons.Rounded.Umbrella, stringResource(R.string.wr_rain_chance), fmt.pct(now.precipChance)),
        Stat(Icons.Rounded.WaterDrop, stringResource(CoreR.string.m_metric_humidity), fmt.pct(now.humidity)),
        Stat(Icons.Rounded.WbSunny, stringResource(CoreR.string.m_metric_uv), uvText(now.uv)),
    )

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onRefresh, buttonSize = EdgeButtonSize.ExtraSmall, enabled = !state.refreshing) {
                if (state.refreshing) CircularProgressIndicator(Modifier.size(24.dp))
                else Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.wr_refresh))
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text(
                        state.place.name,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item {
                Hero(now, fmt, morph(spec))
            }
            item {
                Text(
                    WeatherInfo.describe(now.code, now.isDay),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).then(morph(spec)),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            item {
                Text(
                    stringResource(R.string.wr_high_low, fmt.temp(now.high), fmt.temp(now.low)),
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 6.dp).then(morph(spec)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            warnings.forEach { w ->
                item {
                    WarningCard(w, fmt, nowSec, { openWarning = w }, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec))
                }
            }
            item { Note(summary(f, fmt, nowSec, now.code), spec) }
            item { SectionHeader(stringResource(CoreR.string.d_card_hourly), spec) }
            item {
                HourCard(hours, fmt, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec))
            }
            // Without these a forecast that's hours old says nothing about the next ones.
            if (minutes.isNotEmpty()) {
                item { SectionHeader(stringResource(CoreR.string.d_card_nowcast), spec) }
                item {
                    RainCard(
                        nowcastText(f, fmt, nowSec) ?: stringResource(CoreR.string.m_nowcast_dry), minutes, fmt,
                        Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec),
                    )
                }
            }
            item { SectionHeader(stringResource(CoreR.string.d_card_radar), spec) }
            item {
                RadarCard(state.place, radar, fmt, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec))
            }
            item {
                Text(
                    RainViewer.CREDIT,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).then(morph(spec)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            item { SectionHeader(stringResource(CoreR.string.d_card_daily), spec) }
            days.forEach { d ->
                item {
                    DayCard(d, fmt, today, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec))
                }
            }
            item { SectionHeader(stringResource(R.string.wr_now), spec) }
            stats.forEach { s ->
                item {
                    StatCard(s, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec))
                }
            }
            item { SectionHeader(stringResource(CoreR.string.m_metric_wind), spec) }
            item { WindCard(now, fmt, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec)) }
            item { WindHoursCard(hours, fmt, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec)) }
            if (!now.pressure.isNaN()) {
                item { SectionHeader(stringResource(CoreR.string.m_metric_pressure), spec) }
                item {
                    PressureCard(now.pressure, trend?.label, pressures, nowSec, fmt, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec))
                }
                if (trend != null) item { Note(trend.headache ?: trend.text, spec) }
            }
            item {
                Button(
                    onClick = { pickModel = true },
                    modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 8.dp).transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    secondaryLabel = { Text(model.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    label = { Text(stringResource(CoreR.string.s_data_group_model), maxLines = 2, overflow = TextOverflow.Ellipsis) },
                )
            }
            item {
                SwitchButton(
                    checked = WatchSettings.isImperial(state.settings),
                    onCheckedChange = onImperial,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text(stringResource(R.string.wr_imperial), maxLines = 2) },
                )
            }
            item {
                val updated = stringResource(R.string.wr_updated, fmt.time(f.fetchedAt / 1000))
                Text(
                    if (state.failed) updated + "\n" + stringResource(R.string.wr_offline) else updated,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).then(morph(spec)),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    WarningDialog(openWarning, fmt, nowSec) { openWarning = null }
    ModelDialog(pickModel, model.id, { pickModel = false; onModel(it) }) { pickModel = false }
}

/** A sentence or two between the cards. */
@Composable
private fun TransformingLazyColumnItemScope.Note(text: String, spec: TransformationSpec) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).then(morph(spec)),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/**
 * For list items that aren't Material surfaces: shrink and fade them near the top and bottom
 * edges like the cards, instead of letting the round screen cut them off.
 */
private fun TransformingLazyColumnItemScope.morph(spec: TransformationSpec): Modifier =
    Modifier.transformedHeight(this, spec).graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } }

private fun uvText(uv: Double): String =
    if (uv.isNaN()) "–" else "${Math.round(uv)} · ${WeatherInfo.uvLevel(uv)}"

/** The weather icon in a cookie shape beside the temperature, like the phone's main screen. */
@Composable
private fun Hero(now: Conditions, fmt: Fmt, modifier: Modifier = Modifier) {
    val art = weatherArt(now.sky, now.isDay)
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            fmt.temp(now.temp),
            style = MaterialTheme.typography.numeralLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
            // A long reading ("-12°", "104°") shrinks instead of being cut off.
            autoSize = TextAutoSize.StepBased(minFontSize = 26.sp, maxFontSize = MaterialTheme.typography.numeralLarge.fontSize),
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(6.dp))
        Box(Modifier.size(52.dp).clip(CookieShape)) {
            Image(painterResource(art.background), contentDescription = null, modifier = Modifier.fillMaxSize())
            Image(
                painterResource(art.foreground),
                contentDescription = WeatherInfo.describe(now.code, now.isDay),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * The minimum height of a Material card. A card puts shorter content at its top, so rows fill this
 * height (minus the card's padding) and centre their own content.
 */
private val CardMinHeight = 64.dp

private class Stat(val icon: ImageVector, val label: String, val value: String)

@Composable
private fun StatCard(stat: Stat, modifier: Modifier, transformation: SurfaceTransformation) {
    Card(
        modifier = modifier,
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(Modifier.heightIn(min = CardMinHeight - 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(stat.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    stat.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(stat.value, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.SectionHeader(text: String, spec: TransformationSpec) {
    ListHeader(
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
    ) {
        Text(text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private val HourRowPadding = 10.dp

/** Shown under a day when rain is likely enough to matter. */
private fun rainText(fmt: Fmt, chance: Double): String = if (chance.isNaN() || chance < RAIN_MATTERS) "" else fmt.pct(chance)

/**
 * Hours in one card that scrolls sideways, with what [column] says about each. The columns are sized so the last visible
 * one is cut off, which shows there is more.
 */
@Composable
internal fun HoursCard(
    hours: List<Hour>, fmt: Fmt, modifier: Modifier, transformation: SurfaceTransformation,
    below: @Composable () -> Unit = {}, column: @Composable (Hour) -> Unit,
) {
    Card(
        modifier = modifier,
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        // The side padding is inside the scrolling row, so hours slide up to the edge of the card.
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val visible = if (maxWidth >= 200.dp) 4.5f else 3.6f
            val columnWidth = (maxWidth - HourRowPadding) / visible
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = HourRowPadding)) {
                hours.forEach { h ->
                    Column(
                        Modifier.widthIn(min = columnWidth).padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            fmt.hour(h.time),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        column(h)
                    }
                }
            }
        }
        below()
    }
}

/** The next hours: time, weather glyph, temperature and the chance of rain. */
@Composable
private fun HourCard(hours: List<Hour>, fmt: Fmt, modifier: Modifier, transformation: SurfaceTransformation) {
    // With rain on the way every hour gets a percentage, so no column has an empty last line.
    val showRain = hours.any { it.precipProb >= RAIN_MATTERS }
    HoursCard(hours, fmt, modifier, transformation) { h ->
        WeatherGlyph(h.code, h.isDay, Modifier.padding(vertical = 3.dp).size(22.dp))
        Text(fmt.temp(h.temp), style = MaterialTheme.typography.titleSmall, maxLines = 1)
        if (showRain) {
            val likely = h.precipProb >= RAIN_MATTERS
            Text(
                if (h.precipProb.isNaN()) "–" else fmt.pct(h.precipProb),
                style = MaterialTheme.typography.labelSmall,
                color = if (likely) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 1,
            )
        }
    }
}

/** One day: name and chance of rain, the glyph, then the high above the low. */
@Composable
private fun DayCard(day: Day, fmt: Fmt, today: LocalDate, modifier: Modifier, transformation: SurfaceTransformation) {
    Card(
        // Slightly inset and flatter than the other cards: with two lines on each side a full-width
        // day card would touch the curve of the screen before the list starts shrinking it.
        modifier = modifier.padding(horizontal = 4.dp),
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(Modifier.heightIn(min = CardMinHeight - 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    fmt.dayName(day.date, today),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val rain = rainText(fmt, day.precipProbMax)
                if (rain.isNotEmpty()) {
                    Text(rain, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                }
            }
            WeatherGlyph(day.code, true, Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(fmt.temp(day.max), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    fmt.temp(day.min),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Permission and error screens: an icon, a sentence and one button. */
@Composable
private fun MessageScreen(
    icon: ImageVector,
    text: String,
    action: String,
    onAction: () -> Unit,
    listState: TransformingLazyColumnState,
) {
    val spec = rememberTransformationSpec()
    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onAction, buttonSize = EdgeButtonSize.Medium) {
                Text(action, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                Box(Modifier.fillMaxWidth().then(morph(spec)), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                }
            }
            item {
                Text(
                    text,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).then(morph(spec)),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
