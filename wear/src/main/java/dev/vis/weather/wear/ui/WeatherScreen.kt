package dev.vis.weather.wear.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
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
import dev.vis.weather.core.R as CoreR
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.wear.Conditions
import dev.vis.weather.wear.R
import dev.vis.weather.wear.WatchSettings
import dev.vis.weather.wear.WeatherUiState
import dev.vis.weather.wear.weatherArt

/**
 * The watch app: one scrolling screen with the current conditions.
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
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    nowSec: Long = System.currentTimeMillis() / 1000,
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
                is WeatherUiState.Ready -> WeatherList(state, nowSec, onRefresh, onImperial, listState)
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
    listState: TransformingLazyColumnState,
) {
    val f = state.forecast
    val fmt = Fmt(state.settings, f.zone)
    val now = Conditions.of(f, nowSec)
    val spec = rememberTransformationSpec()
    val stats = listOf(
        Stat(Icons.Rounded.Thermostat, stringResource(CoreR.string.m_metric_feels), fmt.temp(now.feelsLike)),
        Stat(Icons.Rounded.Air, stringResource(CoreR.string.m_metric_wind), "${fmt.wind(now.windKmh)} ${WeatherInfo.compass(now.windDir)}"),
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
            stats.forEach { s ->
                item {
                    StatCard(s, Modifier.fillMaxWidth().transformedHeight(this, spec), SurfaceTransformation(spec))
                }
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

private class Stat(val icon: ImageVector, val label: String, val value: String)

@Composable
private fun StatCard(stat: Stat, modifier: Modifier, transformation: SurfaceTransformation) {
    Card(
        modifier = modifier,
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
