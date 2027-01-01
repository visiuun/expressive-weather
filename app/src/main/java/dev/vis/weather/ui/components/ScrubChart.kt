@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.vis.weather.ui.effects.WeatherHaptics
import kotlin.math.ceil
import kotlin.math.roundToInt

/** One set of values in a [ScrubChart]. [lo] and [hi] fix its scale; without them it fits the values. */
class ScrubLine(
    val values: List<Double>,
    val color: Color,
    val lo: Double? = null,
    val hi: Double? = null,
    val bars: Boolean = false,
    val barColor: ((Double) -> Color)? = null,
)

/**
 * All hours at once in the width of the card. Drag sideways or tap to read one: a line snaps to the hour and a pill
 * above it shows the time and the values. Screen readers see it as a slider that speaks the same text.
 *
 * @param second drawn as a dashed line; it shares the scale of [main] unless it has its own.
 * @param axis the short time under the chart, [time] the full one in the pill.
 * @param bound writes a value at the edges of the scale.
 */
@Composable
fun ScrubChart(
    name: String,
    count: Int,
    main: ScrubLine,
    second: ScrubLine?,
    axis: (Int) -> String,
    time: (Int) -> String,
    readout: (Int) -> List<String>,
    bound: (Double) -> String,
    start: Int,
    haptics: WeatherHaptics,
    modifier: Modifier = Modifier,
    icon: ((Int) -> Pair<Int, Boolean>)? = null,
    key: Any? = null,
) {
    if (count == 0) return
    var picked by rememberSaveable(key, count) { mutableIntStateOf(start.coerceIn(0, count - 1)) }
    val pick by rememberUpdatedState { i: Int ->
        val to = i.coerceIn(0, count - 1)
        if (to != picked) {
            picked = to
            haptics.onTick()
        }
    }
    val cs = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant)
    val ring = cardBackdrop()
    val at by animateFloatAsState((picked + 0.5f) / count, MaterialTheme.motionScheme.fastSpatialSpec(), label = "scrub")
    val texts = readout(picked).filter { it.isNotEmpty() }

    Column(
        modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = name
            stateDescription = (listOf(time(picked)) + texts).joinToString(", ")
            progressBarRangeInfo = ProgressBarRangeInfo(picked.toFloat(), 0f..(count - 1).toFloat().coerceAtLeast(1f), (count - 2).coerceAtLeast(0))
            setProgress { v -> pick(v.roundToInt()); true }
        },
    ) {
        Surface(
            // Follows the line, but never leaves the card.
            Modifier.layout { measurable, constraints ->
                val p = measurable.measure(constraints.copy(minWidth = 0))
                val x = (constraints.maxWidth * at - p.width / 2f).roundToInt().coerceIn(0, (constraints.maxWidth - p.width).coerceAtLeast(0))
                layout(constraints.maxWidth, p.height) { p.place(x, 0) }
            },
            shape = CircleShape,
            color = cs.secondaryContainer,
            contentColor = cs.onSecondaryContainer,
        ) {
            Row(
                Modifier.height(36.dp).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(time(picked), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                icon?.invoke(picked)?.let { (code, day) -> WeatherIcon(code, day, Modifier.size(22.dp)) }
                texts.forEachIndexed { i, t ->
                    Text(
                        t,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (i == texts.lastIndex && i > 0) Modifier.weight(1f, fill = false) else Modifier,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(count) { detectTapGestures { pick((it.x / size.width * count).toInt()) } }
                .pointerInput(count) {
                    detectHorizontalDragGestures(onDragStart = { pick((it.x / size.width * count).toInt()) }) { change, _ ->
                        change.consume()
                        pick((change.position.x / size.width * count).toInt())
                    }
                },
        ) {
            val slot = size.width / count
            val axisH = 20.dp.toPx()
            val top = 18.dp.toPx()
            val bottom = size.height - axisH - 8.dp.toPx()
            fun x(i: Int) = slot * (i + 0.5f)

            fun scale(l: ScrubLine, with: List<Double> = emptyList()): Pair<Double, Double> {
                val v = (l.values + with).filter { !it.isNaN() }
                val lo = l.lo ?: v.minOrNull() ?: 0.0
                val hi = l.hi ?: v.maxOrNull() ?: 1.0
                return lo to if (hi - lo > 1e-6) hi else lo + 1
            }
            val own = second?.let { it.lo != null || it.hi != null } == true
            val (lo, hi) = scale(main, if (own) emptyList() else second?.values.orEmpty())
            fun y(v: Double, s: Pair<Double, Double> = lo to hi) =
                bottom - ((v - s.first) / (s.second - s.first)).toFloat().coerceIn(0f, 1f) * (bottom - top)

            // The edges of the scale
            listOf(hi to top, lo to bottom).forEach { (v, yy) ->
                drawLine(cs.outlineVariant.copy(alpha = 0.5f), Offset(0f, yy), Offset(size.width, yy), 1.dp.toPx())
                val m = measurer.measure(bound(v), small)
                if (v == hi || main.lo == null) drawText(m, topLeft = Offset(0f, yy - m.size.height - 1.dp.toPx()))
            }

            // A line with gaps where a value is missing
            fun line(l: ScrubLine, s: Pair<Double, Double>): List<Path> {
                val runs = ArrayList<MutableList<Offset>>()
                var open = false
                l.values.forEachIndexed { i, v ->
                    if (v.isNaN()) { open = false; return@forEachIndexed }
                    if (!open) runs += mutableListOf<Offset>()
                    open = true
                    runs.last() += Offset(x(i), y(v, s))
                }
                return runs.map { pts ->
                    Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) {
                            val mx = (pts[i - 1].x + pts[i].x) / 2
                            cubicTo(mx, pts[i - 1].y, mx, pts[i].y, pts[i].x, pts[i].y)
                        }
                    }
                }
            }

            if (main.bars) {
                val bw = slot * 0.64f
                main.values.forEachIndexed { i, v ->
                    if (v.isNaN() || v <= lo) return@forEachIndexed
                    val h = maxOf(bottom - y(v), minOf(bw, 3.dp.toPx()))
                    val c = main.barColor?.invoke(v) ?: main.color
                    drawRoundRect(if (i == picked) c else c.copy(alpha = 0.7f), Offset(x(i) - bw / 2, bottom - h), Size(bw, h), CornerRadius(minOf(bw, h) / 2))
                }
            } else {
                line(main, lo to hi).forEach { p ->
                    val b = p.getBounds()
                    val fill = Path().apply { addPath(p); lineTo(b.right, bottom); lineTo(b.left, bottom); close() }
                    drawPath(fill, Brush.verticalGradient(listOf(main.color.copy(alpha = 0.28f), main.color.copy(alpha = 0.02f)), top, bottom))
                    drawPath(p, main.color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            val secondScale = if (own) scale(second) else lo to hi
            second?.let { s ->
                line(s, secondScale).forEach {
                    drawPath(it, s.color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))))
                }
            }

            // The picked hour
            val px = at * size.width
            drawLine(cs.onSurface.copy(alpha = 0.55f), Offset(px, 0f), Offset(px, bottom), 2.dp.toPx(), cap = StrokeCap.Round)
            fun dot(v: Double, s: Pair<Double, Double>, c: Color, r: Float) {
                if (v.isNaN()) return
                drawCircle(ring, r + 2.dp.toPx(), Offset(x(picked), y(v, s)))
                drawCircle(c, r, Offset(x(picked), y(v, s)))
            }
            second?.let { dot(it.values[picked], secondScale, it.color, 4.dp.toPx()) }
            if (!main.bars) dot(main.values[picked], lo to hi, main.color, 6.dp.toPx())

            // As many times as fit, evenly spaced
            val labels = List(count) { axis(it) }
            val widest = labels.maxOf { measurer.measure(it, small).size.width } + 14.dp.toPx()
            val step = listOf(1, 2, 3, 4, 6, 8, 12).firstOrNull { it * slot >= widest } ?: ceil(widest / slot).toInt()
            for (i in 0 until count step step) {
                val m = measurer.measure(labels[i], small)
                val tx = (x(i) - m.size.width / 2).coerceIn(0f, size.width - m.size.width)
                drawText(m, topLeft = Offset(tx, size.height - m.size.height))
            }
        }
    }
}
