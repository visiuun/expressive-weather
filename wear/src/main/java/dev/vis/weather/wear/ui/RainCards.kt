package dev.vis.weather.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import dev.vis.weather.data.Minute
import dev.vis.weather.data.Place
import dev.vis.weather.ui.Fmt
import dev.vis.weather.wear.Radar
import dev.vis.weather.wear.RadarSource
import dev.vis.weather.wear.RainViewer
import kotlinx.coroutines.delay
import dev.vis.weather.core.R as CoreR

private val RainBlue = Color(0xFF4A9EFF)

/** A light map turned dark, so it suits the watch's black screen and the rain stands out. */
private val DarkMap = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.20f, -0.33f, -0.07f, 0f, 168f,
            -0.20f, -0.33f, -0.07f, 0f, 172f,
            -0.20f, -0.33f, -0.07f, 0f, 180f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/** The rain of the next 3 hours in steps of 15 minutes, with a sentence that says when it starts or stops. */
@Composable
internal fun RainCard(text: String, minutes: List<Minute>, fmt: Fmt, modifier: Modifier, transformation: SurfaceTransformation) {
    val wet = minutes.any { it.precip >= 0.1 }
    Card(
        modifier = modifier,
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (wet) {
            Spacer(Modifier.height(8.dp))
            val track = MaterialTheme.colorScheme.surfaceContainerHigh
            // Light rain stays low; only a real shower (1 mm in 15 minutes) fills the height.
            val top = maxOf(minutes.maxOf { if (it.precip.isNaN()) 0.0 else it.precip }, 1.0)
            Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                val gap = 3.dp.toPx()
                val w = (size.width - gap * (minutes.size - 1)) / minutes.size
                val r = CornerRadius(w / 2)
                minutes.forEachIndexed { i, m ->
                    val x = i * (w + gap)
                    drawRoundRect(track, Offset(x, 0f), Size(w, size.height), r)
                    if (m.precip > 0) {
                        val h = ((m.precip / top).toFloat() * size.height).coerceIn(w, size.height)
                        drawRoundRect(RainBlue, Offset(x, size.height - h), Size(w, h), r)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(minutes.first(), minutes.last()).forEach {
                    Text(fmt.time(it.time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * The rain of the last 2 hours around the place. It plays twice and then stays on the newest image, so a watch that's
 * left open doesn't keep drawing; a tap plays it again.
 */
@Composable
internal fun RadarCard(place: Place, source: RadarSource, fmt: Fmt, modifier: Modifier, transformation: SurfaceTransformation) {
    val context = LocalContext.current
    val radar by produceState(Radar(null, null), place.key, source) { source.around(context, place).collect { value = it } }
    val frames = radar.frames.orEmpty()
    var plays by remember { mutableIntStateOf(0) }
    /** How many frames before the newest one is shown, so that frames added in front don't move it. */
    var back by remember { mutableIntStateOf(0) }
    LaunchedEffect(frames.size, plays) {
        back = 0
        if (frames.size < 2) return@LaunchedEffect
        delay(1200)
        repeat(2) {
            for (b in frames.lastIndex downTo 0) {
                back = b
                delay(if (b == 0) 1500 else 450)
            }
        }
    }
    val frame = frames.getOrNull(frames.lastIndex - back)
    Card(
        onClick = { plays++ },
        modifier = modifier,
        transformation = transformation,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(RainViewer.WIDTH / RainViewer.HEIGHT.toFloat()), contentAlignment = Alignment.Center) {
            radar.map?.let {
                Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = DarkMap)
            }
            frame?.let {
                Image(
                    remember(it) { it.image.asImageBitmap() }, stringResource(CoreR.string.d_card_radar),
                    Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.85f,
                )
            }
            if (radar.frames == null) {
                CircularProgressIndicator(Modifier.size(28.dp))
            } else if (frame == null) {
                Text(stringResource(CoreR.string.radar_unavailable), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            } else {
                // Where you are
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryDim))
                }
                Text(
                    fmt.time(frame.time),
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.7f)).padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
