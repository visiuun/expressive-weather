@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.vis.weather.R
import dev.vis.weather.data.Place
import dev.vis.weather.ui.theme.LocalAppColors
import java.util.Locale

/** Pick any spot: the pin stays in the middle and the map moves under it. */
@Composable
fun PickPlaceScreen(start: Place?, onBack: () -> Unit, onPick: (lat: Double, lon: Double) -> Unit) {
    val context = LocalContext.current
    remember { TileLoader.init(context) }
    DisposableEffect(Unit) {
        onDispose {
            TileLoader.cancelAll()
            TileLoader.trimMemory()
        }
    }
    val dark = LocalAppColors.current.isDark
    val cs = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val camera = rememberSaveable(saver = MapCamera.Saver) {
        if (start == null) MapCamera(Mercator.x(10.0), Mercator.y(25.0), MIN_ZOOM)
        else MapCamera(Mercator.x(start.lon), Mercator.y(start.lat), 12.0)
    }
    camera.tileSize = with(density) { 256.dp.toPx() }
    val baseSource = TileLoader.basemap(dark)
    val baseFilter = if (dark && baseSource === TileSource.Osm) DarkMapFilter else null
    val position by remember { derivedStateOf { String.format(Locale.US, "%.4f, %.4f", Mercator.lat(camera.y), Mercator.lon(camera.x)) } }

    Box(Modifier.fillMaxSize().clipToBounds().background(cs.surfaceContainerLow)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged {
                    camera.width = it.width
                    camera.height = it.height
                }
                .mapGestures(camera, scope) { motion.defaultSpatialSpec() },
        ) {
            TileLoader.version.intValue // repaint when tiles arrive
            drawTiles(camera, baseSource, 1f, priority = 0, colorFilter = baseFilter)
            TileLoader.endPass()
        }

        // The icon's tip is 2/24 above its bottom edge; that point has to be in the middle of the map.
        Box(Modifier.align(Alignment.Center).size(10.dp, 5.dp).background(cs.scrim.copy(alpha = 0.35f), CircleShape))
        Icon(
            Icons.Rounded.LocationOn, null,
            Modifier.align(Alignment.Center).size(56.dp).offset(y = (-56 * (0.5f - 2f / 24)).dp),
            tint = cs.primary,
        )

        Row(
            Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(12.dp).widthIn(max = 560.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerHigh.copy(alpha = 0.96f), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.s_back)) }
                    Text(stringResource(R.string.s_loc_map_hint), Modifier.weight(1f).padding(start = 4.dp, end = 16.dp), style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(12.dp).widthIn(max = 420.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(shape = CircleShape, color = cs.surfaceContainerHigh.copy(alpha = 0.9f), modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    if (TileLoader.cartoBlocked.value) "© OpenStreetMap contributors" else "© OpenStreetMap © CARTO",
                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                )
            }
            Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerHigh.copy(alpha = 0.96f), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(position, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Button(
                        onClick = {
                            camera.animJob?.cancel()
                            // The position as shown: without the map's rounding errors, the same spot is the same place.
                            val (lat, lon) = position.split(", ").map { it.toDouble() }
                            onPick(lat, lon)
                        },
                        modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                    ) { Text(stringResource(R.string.s_loc_map_use)) }
                }
            }
        }
    }
}
