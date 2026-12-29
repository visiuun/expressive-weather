@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui

import androidx.compose.ui.res.stringResource
import dev.vis.weather.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import dev.vis.weather.data.Place
import dev.vis.weather.ui.components.ShapeBadge
import java.util.Locale

/** Shape for an item in an M3 Expressive segmented list. */
fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val big = 24.dp
    val small = 6.dp
    return when {
        count == 1 -> RoundedCornerShape(big)
        index == 0 -> RoundedCornerShape(big, big, small, small)
        index == count - 1 -> RoundedCornerShape(small, small, big, big)
        else -> RoundedCornerShape(small)
    }
}

@Composable
fun LocationsScreen(
    state: UiState,
    search: SearchState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    /** Search OpenStreetMap; true for only when nothing was found yet. */
    onSearchOsm: (Boolean) -> Unit,
    onPickOnMap: () -> Unit,
    onUseCurrent: () -> Unit,
    onSelect: (Place) -> Unit,
    onRemove: (Place) -> Unit,
    onRename: (Place, String) -> Unit,
    onSaveLinked: (Place) -> Unit,
) {
    val focus = LocalFocusManager.current
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    state.places.firstOrNull { it.key == renaming }?.let { p ->
        RenameDialog(p, onRename = { onRename(p, it) }, onDismiss = { renaming = null })
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.s_back)) }
            TextField(
                value = search.query,
                onValueChange = onQuery,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                placeholder = { Text(stringResource(R.string.s_loc_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (search.query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.s_loc_clear)) }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); onSearchOsm(true) }),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp,
                bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val w = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            if (search.query.isNotBlank()) {
                if (search.searching) {
                    item {
                        Box(w.padding(32.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                    }
                } else if (search.error != null || search.osmError != null) {
                    item { Hint((search.error ?: search.osmError).orEmpty(), w) }
                } else if (search.answered && search.results.isEmpty() && search.osm.isNullOrEmpty() && !search.osmSearching) {
                    item { Hint(stringResource(R.string.s_loc_no_results, search.query), w) }
                }
                itemsIndexed(search.results, key = { i, p -> "r$i${p.key}" }) { i, p ->
                    ResultRow(p, i, search.results.size, w, if (search.position) 4 else 2) { focus.clearFocus(); onSelect(p) }
                }
                val osm = search.osm.orEmpty()
                if (osm.isNotEmpty()) {
                    item(key = "osm-label") { SectionLabel("© OpenStreetMap contributors", w.padding(top = if (search.results.isEmpty()) 0.dp else 18.dp)) }
                    itemsIndexed(osm, key = { i, p -> "o$i${p.key}" }) { i, p ->
                        ResultRow(p, i, osm.size, w, 2) { focus.clearFocus(); onSelect(p) }
                    }
                }
                if (search.osmSearching) {
                    item(key = "osm-loading") { Box(w.padding(32.dp), contentAlignment = Alignment.Center) { LoadingIndicator() } }
                } else if (search.answered || search.error != null) {
                    // What else to try when the place isn't in the list.
                    val askOsm = search.osm == null && !search.position && search.error == null
                    if (askOsm) item(key = "osm-search") {
                        PlaceRow(
                            title = stringResource(R.string.s_loc_more),
                            subtitle = stringResource(R.string.s_loc_more_sub),
                            icon = Icons.Rounded.TravelExplore,
                            shape = MaterialShapes.Cookie7Sided,
                            index = 0, count = 2,
                            selected = false,
                            modifier = w.padding(top = 18.dp),
                            onClick = { focus.clearFocus(); onSearchOsm(false) },
                        )
                    }
                    if (!search.position) item(key = "map") {
                        MapRow(if (askOsm) 1 else 0, if (askOsm) 2 else 1, if (askOsm) w else w.padding(top = 18.dp)) { focus.clearFocus(); onPickOnMap() }
                    }
                }
            } else {
                state.linked?.takeIf { l -> state.places.none { it.key == l.key } }?.let { p ->
                    item(key = "linked-label") { SectionLabel(stringResource(R.string.s_loc_linked), w) }
                    item(key = "linked") {
                        PlaceRow(
                            title = p.name,
                            subtitle = p.region,
                            icon = Icons.Rounded.Link,
                            shape = MaterialShapes.Pill,
                            index = 0, count = 1,
                            selected = true,
                            modifier = w.padding(bottom = 18.dp),
                            onClick = onBack,
                            trailing = {
                                IconButton(onClick = { onSaveLinked(p) }) { Icon(Icons.Rounded.BookmarkAdd, stringResource(R.string.s_loc_save, p.name)) }
                            },
                        )
                    }
                }
                item { SectionLabel(stringResource(R.string.s_loc_your_location), w) }
                item {
                    PlaceRow(
                        title = stringResource(R.string.s_loc_current),
                        subtitle = state.currentPlace?.let { listOf(it.name, it.region).filter { s -> s.isNotBlank() }.joinToString(", ") }
                            ?: stringResource(R.string.s_loc_current_sub),
                        icon = Icons.Rounded.MyLocation,
                        shape = MaterialShapes.Cookie7Sided,
                        index = 0, count = 1,
                        selected = state.usingCurrent,
                        modifier = w,
                        onClick = onUseCurrent,
                    )
                }
                item { SectionLabel(stringResource(R.string.s_loc_saved), w.padding(top = 18.dp)) }
                item(key = "map") { MapRow(0, state.places.size + 1, w, onPickOnMap) }
                if (state.places.isEmpty()) {
                    item { Hint(stringResource(R.string.s_loc_empty), w) }
                }
                itemsIndexed(state.places, key = { _, p -> p.key }) { i, p ->
                    PlaceRow(
                        title = p.name,
                        subtitle = p.region,
                        icon = Icons.Rounded.LocationOn,
                        shape = MaterialShapes.Clover4Leaf,
                        index = i + 1,
                        count = state.places.size + 1,
                        selected = !state.usingCurrent && state.activePlace?.key == p.key,
                        modifier = w.animateItem(),
                        onClick = { onSelect(p) },
                        trailing = {
                            IconButton(onClick = { renaming = p.key }) { Icon(Icons.Rounded.Edit, stringResource(R.string.s_loc_rename, p.name)) }
                            IconButton(onClick = { onRemove(p) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.s_loc_remove, p.name)) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultRow(p: Place, index: Int, count: Int, modifier: Modifier, decimals: Int, onClick: () -> Unit) {
    val position = String.format(Locale.US, "%.${decimals}f, %.${decimals}f", p.lat, p.lon)
    PlaceRow(
        title = p.name,
        subtitle = listOf(p.region, position).filter { it.isNotBlank() }.joinToString(" · "),
        icon = Icons.Rounded.Place,
        shape = MaterialShapes.Pill,
        index = index,
        count = count,
        selected = false,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
private fun MapRow(index: Int, count: Int, modifier: Modifier, onClick: () -> Unit) {
    PlaceRow(
        title = stringResource(R.string.s_loc_map),
        subtitle = stringResource(R.string.s_loc_map_sub),
        icon = Icons.Rounded.AddLocationAlt,
        shape = MaterialShapes.Cookie4Sided,
        index = index,
        count = count,
        selected = false,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
private fun RenameDialog(place: Place, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable(place.key, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(place.name, TextRange(0, place.name.length)))
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val save = {
        if (name.text.isNotBlank()) {
            onRename(name.text)
            onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.s_loc_rename_title)) },
        text = {
            OutlinedTextField(
                name, { name = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )
        },
        confirmButton = { TextButton(onClick = save, enabled = name.text.isNotBlank()) { Text(stringResource(R.string.w_cfg_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.s_cancel)) } },
    )
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 8.dp, bottom = 8.dp),
    )
}

@Composable
private fun Hint(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(16.dp),
    )
}

@Composable
private fun PlaceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    shape: RoundedPolygon,
    index: Int,
    count: Int,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = segmentShape(index, count),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(
                icon, shape, size = 42.dp,
                container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (selected) Icon(Icons.Rounded.Check, stringResource(R.string.s_selected), Modifier.padding(horizontal = 8.dp).size(20.dp), tint = MaterialTheme.colorScheme.primary)
            trailing?.invoke()
        }
    }
}
