@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui.game

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import dev.vis.weather.R

object CloudNineGame {
    /** Typed in the place search, these open the game. */
    val codes = setOf("cloud nine", "cloudnine", "cloud 9", "raindrop", "drizzle")

    /** Kept while the app runs, so leaving the screen or turning the phone doesn't lose the game. */
    internal var current: CloudNine? = null

    private fun prefs(context: Context) = context.getSharedPreferences("game", Context.MODE_PRIVATE)
    fun best(context: Context) = prefs(context).getInt("cloud_nine_best", 0)
    fun saveBest(context: Context, v: Int) = prefs(context).edit().putInt("cloud_nine_best", v).apply()
}

private class Look(val icon: ImageVector, val color: Color, val ink: Color)

private val looks = listOf(
    Look(Icons.Rounded.WaterDrop, Color(0xFF8EC9FF), Color(0xFF003355)),
    Look(Icons.Rounded.AcUnit, Color(0xFFD9F3FF), Color(0xFF1B5E7A)),
    Look(Icons.Rounded.Air, Color(0xFF86E3CE), Color(0xFF00483B)),
    Look(Icons.Rounded.Bolt, Color(0xFFFFE066), Color(0xFF5C4300)),
    Look(Icons.Rounded.Bedtime, Color(0xFF9FA8FF), Color(0xFF1C2470)),
    Look(Icons.Rounded.Umbrella, Color(0xFFFFA8C5), Color(0xFF6B1036)),
    Look(Icons.Rounded.Cyclone, Color(0xFFC3A6FF), Color(0xFF3A1477)),
    Look(Icons.Rounded.WbSunny, Color(0xFFFFB25C), Color(0xFF6A3200)),
    Look(Icons.Rounded.Cloud, Color(0xFFFFFFFF), Color(0xFF4A7FB5)),
)

@Composable
fun CloudNineScreen(haptics: Boolean, onExit: () -> Unit) {
    val context = LocalContext.current
    val feedback = LocalHapticFeedback.current
    BackHandler(onBack = onExit)

    var started by remember { mutableStateOf(CloudNineGame.current != null) }
    var game by remember { mutableStateOf(CloudNineGame.current ?: CloudNine()) }
    var over by remember { mutableStateOf(game.over) }
    var score by remember { mutableIntStateOf(game.score) }
    var best by remember { mutableIntStateOf(CloudNineGame.best(context)) }
    // The best score before this game, to tell whether it was beaten.
    var beaten by remember { mutableStateOf(false) }
    var next by remember { mutableIntStateOf(game.next) }
    var frame by remember { mutableLongStateOf(0L) }
    var aim by remember { mutableFloatStateOf(0.5f) }

    fun feel(type: HapticFeedbackType) { if (haptics) feedback.performHapticFeedback(type) }

    fun start() {
        game = CloudNine()
        CloudNineGame.current = game
        started = true
        over = false
        beaten = false
        score = 0
        next = game.next
        aim = 0.5f
    }

    LaunchedEffect(game, started) {
        if (!started || game.over) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (!game.over) {
            val now = withFrameNanos { it }
            game.advance((now - last) / 1e9f)
            last = now
            val merged = game.takeMerges()
            if (merged > 0) feel(if (merged >= 6) HapticFeedbackType.LongPress else HapticFeedbackType.SegmentTick)
            score = game.score
            if (score > best) {
                best = score
                beaten = true
                CloudNineGame.saveBest(context, score)
            }
            frame = now
        }
        over = true
        feel(HapticFeedbackType.Reject)
    }

    val cs = MaterialTheme.colorScheme
    val painters = looks.map { rememberVectorPainter(it.icon) }
    Surface(Modifier.fillMaxSize(), color = cs.surface) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onExit) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.s_game_exit)) }
                Text(stringResource(R.string.s_game_score_best, score, best), style = MaterialTheme.typography.titleMediumEmphasized)
                Spacer(Modifier.weight(1f))
                if (started && !over) {
                    Text(stringResource(R.string.s_game_next), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    val look = looks[next - 1]
                    Surface(shape = CircleShape, color = look.color, modifier = Modifier.size(32.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(look.icon, null, Modifier.size(20.dp), tint = look.ink) }
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
                val width = min(maxWidth, maxHeight / CloudNine.HEIGHT)
                Canvas(
                    Modifier
                        .size(width, width * CloudNine.HEIGHT)
                        .pointerInput(game, started) {
                            if (!started) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                aim = down.position.x / size.width
                                while (true) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    // Taken over by the system, such as a back swipe: don't drop.
                                    if (change.isConsumed) break
                                    aim = change.position.x / size.width
                                    change.consume()
                                    if (!change.pressed) {
                                        if (game.drop(aim)) {
                                            next = game.next
                                            feel(HapticFeedbackType.SegmentFrequentTick)
                                        }
                                        break
                                    }
                                }
                            }
                        },
                ) {
                    frame // redraw every frame
                    val u = size.width
                    drawRoundRect(cs.surfaceContainerHigh, cornerRadius = CornerRadius(20.dp.toPx()))
                    val line = CloudNine.LINE * u
                    val danger = game.balls.any { it.above > 0.2f }
                    drawLine(
                        if (danger) cs.error else cs.outlineVariant, Offset(16.dp.toPx(), line), Offset(u - 16.dp.toPx(), line), 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
                    )
                    if (started && !game.over) {
                        val x = game.clampAim(aim)
                        if (game.wait == 0f) {
                            drawLine(cs.outlineVariant, Offset(x * u, CloudNine.DROP_Y * u), Offset(x * u, size.height - 12.dp.toPx()), 2.dp.toPx())
                            drawBall(painters, game.held, x * u, CloudNine.DROP_Y * u, CloudNine.radius(game.held) * u, 0f)
                        }
                    }
                    for (b in game.balls) drawBall(painters, b.level, b.x * u, b.y * u, b.r * u, b.angle)
                    for (p in game.pops) {
                        val t = p.age / CloudNine.POP_TIME
                        drawCircle(
                            looks[p.level - 1].color.copy(alpha = (1f - t) * 0.8f), CloudNine.radius(p.level) * u * (1f + t * 0.5f),
                            Offset(p.x * u, p.y * u), style = Stroke(4.dp.toPx() * (1f - t)),
                        )
                    }
                }
                if (!started || over) {
                    Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerLowest, shadowElevation = 6.dp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        Column(
                            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                stringResource(if (over) R.string.s_game_over else R.string.s_game_title),
                                style = MaterialTheme.typography.headlineMediumEmphasized, textAlign = TextAlign.Center,
                            )
                            Text(
                                when {
                                    !over -> stringResource(R.string.s_game_intro)
                                    beaten -> stringResource(R.string.s_game_score_new_best, score)
                                    else -> stringResource(R.string.s_game_score, score)
                                },
                                style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
                            )
                            if (!over) Levels()
                            Button(onClick = ::start) { Text(stringResource(if (over) R.string.s_game_play_again else R.string.s_game_start)) }
                        }
                    }
                }
            }
        }
    }
}

/** All nine levels in order, from a drop to the cloud. */
@Composable
private fun Levels() {
    Row(Modifier.widthIn(max = 280.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        looks.forEachIndexed { i, look ->
            Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape, color = look.color, border = BorderStroke(1.dp, look.ink.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxSize(0.56f + 0.05f * i),
                ) {
                    Box(contentAlignment = Alignment.Center) { Icon(look.icon, null, Modifier.fillMaxSize(0.65f), tint = look.ink) }
                }
            }
        }
    }
}

private fun DrawScope.drawBall(painters: List<Painter>, level: Int, x: Float, y: Float, r: Float, angle: Float) {
    val look = looks[level - 1]
    drawCircle(look.color, r, Offset(x, y))
    drawCircle(look.ink.copy(alpha = 0.25f), r - 1.dp.toPx(), Offset(x, y), style = Stroke(2.dp.toPx()))
    val side = r * 1.3f
    rotate(Math.toDegrees(angle.toDouble()).toFloat(), Offset(x, y)) {
        translate(x - side / 2, y - side / 2) {
            with(painters[level - 1]) { draw(Size(side, side), colorFilter = ColorFilter.tint(look.ink)) }
        }
    }
}
