package dev.vis.weather.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import dev.vis.weather.alerts.Warning
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.ForecastModels
import dev.vis.weather.data.Hour
import dev.vis.weather.data.WeatherInfo
import dev.vis.weather.ui.Fmt
import dev.vis.weather.wear.Conditions
import dev.vis.weather.core.R as CoreR

// ---- Warnings

/** "Until 18:00", or from when until when for a warning that hasn't started. */
@Composable
private fun period(w: Warning, fmt: Fmt, nowSec: Long): String = when {
    w.onset > nowSec && w.expires > 0 -> stringResource(CoreR.string.al_warning_from_until, fmt.dayTime(w.onset), fmt.dayTime(w.expires))
    w.expires > 0 -> stringResource(CoreR.string.al_warning_until, fmt.dayTime(w.expires))
    else -> ""
}

/** An official warning in its own colour. A tap opens all of its text. */
@Composable
internal fun WarningCard(w: Warning, fmt: Fmt, nowSec: Long, onClick: () -> Unit, modifier: Modifier, transformation: SurfaceTransformation) {
    val ink = Color(w.severity.onArgb)
    Card(
        onClick = onClick,
        // Inset like the day cards: its bright corners would touch the curve of the screen.
        modifier = modifier.padding(horizontal = 4.dp),
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = Color(w.severity.argb), contentColor = ink),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Warning, null, Modifier.size(20.dp), tint = ink)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(w.title, color = ink, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val period = period(w, fmt, nowSec)
                if (period.isNotEmpty()) Text(period, color = ink, style = MaterialTheme.typography.labelSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Everything the weather service says about a warning. Swipe it away to go back. */
@Composable
internal fun WarningDialog(warning: Warning?, fmt: Fmt, nowSec: Long, onDismiss: () -> Unit) {
    // Kept while it slides away
    var shown by remember { mutableStateOf(warning) }
    if (warning != null) shown = warning
    Dialog(visible = warning != null, onDismissRequest = onDismiss) {
        shown?.let { WarningText(it, fmt, nowSec) }
    }
}

@Composable
internal fun WarningText(w: Warning, fmt: Fmt, nowSec: Long) {
    val list = rememberTransformingLazyColumnState()
    val paragraphs = listOf(w.headline.takeIf { it != w.title }.orEmpty(), w.description).flatMap { it.split("\n\n") }.map { it.trim() }.filter { it.isNotEmpty() }
    val advice = w.instruction.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
    ScreenScaffold(scrollState = list) { contentPadding ->
        TransformingLazyColumn(state = list, contentPadding = contentPadding) {
            item {
                ListHeader(Modifier.fillMaxWidth()) { Text(w.title, textAlign = TextAlign.Center) }
            }
            item {
                Line(
                    listOf(stringResource(CoreR.string.al_warning_card_label, w.severity.colorName, w.hazard.label), period(w, fmt, nowSec))
                        .filter { it.isNotEmpty() }.joinToString("\n"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            paragraphs.forEach { item { Line(it) } }
            if (advice.isNotEmpty()) {
                item { ListHeader(Modifier.fillMaxWidth()) { Text(stringResource(CoreR.string.al_warning_what_to_do), textAlign = TextAlign.Center) } }
                advice.forEach { item { Line(it) } }
            }
            item { Line(stringResource(CoreR.string.al_warning_issued_by_via, w.sender, w.source), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun Line(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(
        text, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        color = color, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
    )
}

// ---- Wind

/** An arrow that points where the wind blows to, with north at the top. */
@Composable
private fun WindArrow(from: Double, modifier: Modifier) {
    if (from.isNaN()) Spacer(modifier)
    else Icon(Icons.Rounded.Navigation, null, modifier.rotate((from + 180).toFloat()), tint = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun WindCard(now: Conditions, fmt: Fmt, modifier: Modifier, transformation: SurfaceTransformation) {
    Card(
        modifier = modifier,
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WindArrow(now.windDir, Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(fmt.wind(now.windKmh), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    stringResource(CoreR.string.dt_wind_from, WeatherInfo.compass(now.windDir), WeatherInfo.beaufort(now.windKmh)),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (!now.windGust.isNaN()) {
                    Text(
                        stringResource(CoreR.string.dt_wind_gusts_up_to, fmt.wind(now.windGust)),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** The wind of the next hours: direction, speed and, in colour, gusts. */
@Composable
internal fun WindHoursCard(hours: List<Hour>, fmt: Fmt, modifier: Modifier, transformation: SurfaceTransformation) {
    HoursCard(
        // Inset like the day cards: with four lines its corners would touch the curve of the screen.
        hours, fmt, modifier.padding(horizontal = 4.dp), transformation,
        below = {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, start = 12.dp, end = 12.dp), horizontalArrangement = Arrangement.Center) {
                Text(fmt.windUnit, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(CoreR.string.dt_gusts), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) { h ->
        WindArrow(h.windDir, Modifier.padding(vertical = 3.dp).size(18.dp))
        Text(fmt.windNum(h.windSpeed), style = MaterialTheme.typography.titleSmall, maxLines = 1)
        Text(fmt.windNum(h.windGust), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

// ---- Barometer

/** The pressure from 12 hours ago to 12 hours ahead. */
internal fun pressureAround(f: Forecast, nowSec: Long): List<Hour> =
    f.hourlyAll.filter { it.time in nowSec - 12 * 3600L..nowSec + 12 * 3600L && !it.pressure.isNaN() }

/** The air pressure at sea level: now, whether it rises or falls, and a line from 12 hours ago to 12 hours ahead. */
@Composable
internal fun PressureCard(hpa: Double, trend: String?, hours: List<Hour>, nowSec: Long, fmt: Fmt, modifier: Modifier, transformation: SurfaceTransformation) {
    Card(
        modifier = modifier,
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            "${fmt.pressureNum(hpa)} ${fmt.pressureUnit}", Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 1,
        )
        if (trend != null) {
            Text(
                trend, Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (hours.size > 2) {
            val past = MaterialTheme.colorScheme.onSurfaceVariant
            val ahead = MaterialTheme.colorScheme.primary
            val dot = MaterialTheme.colorScheme.onSurface
            Spacer(Modifier.height(6.dp))
            Canvas(Modifier.fillMaxWidth().height(26.dp)) {
                val inset = 4.dp.toPx()
                val start = hours.first().time
                val span = (hours.last().time - start).toFloat()
                val low = hours.minOf { it.pressure }
                val high = hours.maxOf { it.pressure }
                // At least 6 hPa from bottom to top, so a steady day looks steady.
                val range = maxOf(high - low, 6.0)
                val bottom = (high + low) / 2 - range / 2
                fun x(t: Long) = inset + (t - start) / span * (size.width - 2 * inset)
                fun y(p: Double) = size.height - inset - ((p - bottom) / range).toFloat() * (size.height - 2 * inset)
                val here = Offset(x(nowSec.coerceIn(start, hours.last().time)), y(hpa.coerceIn(bottom, bottom + range)))
                fun line(points: List<Offset>, color: Color) {
                    val path = Path()
                    points.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
                    drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                val (before, after) = hours.partition { it.time <= nowSec }
                line(before.map { Offset(x(it.time), y(it.pressure)) } + here, past)
                line(listOf(here) + after.map { Offset(x(it.time), y(it.pressure)) }, ahead)
                drawCircle(dot, 4.dp.toPx(), here)
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(hours.first(), hours.last()).forEach {
                    Text(fmt.hour(it.time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---- Forecast model

/** Every weather model the phone app offers, with where each one is best. */
@Composable
internal fun ModelDialog(visible: Boolean, selected: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(visible = visible, onDismissRequest = onDismiss) { ModelList(selected, onPick) }
}

@Composable
internal fun ModelList(selected: String, onPick: (String) -> Unit) {
    val models = remember { ForecastModels.all }
    // Opens at the picked one; it stays in the middle of the screen.
    val list = rememberTransformingLazyColumnState(initialAnchorItemIndex = (models.indexOfFirst { it.id == selected } + 1).takeIf { it > 1 } ?: 0)
    val spec = rememberTransformationSpec()
    ScreenScaffold(scrollState = list) { contentPadding ->
        TransformingLazyColumn(state = list, contentPadding = contentPadding) {
            item {
                ListHeader(Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
                    Text(stringResource(CoreR.string.s_data_group_model), textAlign = TextAlign.Center)
                }
            }
            models.forEach { m ->
                item {
                    RadioButton(
                        selected = m.id == selected,
                        onSelect = { onPick(m.id) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        secondaryLabel = { Text(m.region, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        label = { Text(m.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }
    }
}
