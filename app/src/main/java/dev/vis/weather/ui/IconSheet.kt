@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package dev.vis.weather.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.data.Settings
import dev.vis.weather.data.WeatherIconPacks
import dev.vis.weather.ui.components.SettingsAction
import dev.vis.weather.ui.components.SettingsItemSurface
import dev.vis.weather.ui.components.WeatherIcon
import dev.vis.weather.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FIND_PACKS_URL = "https://github.com/breezy-weather/breezy-weather-icon-packs"

/** Clear, a cloudy night, rain, snow and thunder: enough to recognise a style by. */
private val SAMPLES = listOf(0 to true, 2 to false, 61 to true, 73 to true, 95 to true)

private class IconStyle(val pack: String, val mono: Boolean, val name: String)

/** What the icon row in Appearance says is active. */
fun iconStyleName(context: Context, s: Settings): String = when {
    WeatherIconPacks.isFont(s.iconPack) && s.monoIcons -> L.s(R.string.s_icons_font)
    s.iconPack != WeatherIconPacks.BUILT_IN && !s.monoIcons ->
        WeatherIconPacks.installed(context).firstOrNull { it.id == s.iconPack }?.name
    else -> null
} ?: L.s(if (s.monoIcons) R.string.s_ap_icons_mono else R.string.s_ap_icons_colour)

/** Built-in icons, installed icon packs and the imported icon font, each with a few samples. */
@Composable
fun IconSheet(settings: Settings, update: ((Settings) -> Settings) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var packs by remember { mutableStateOf(WeatherIconPacks.installed(context)) }
    // Coming back from installing one: list it straight away.
    LifecycleResumeEffect(Unit) {
        WeatherIconPacks.reload()
        packs = WeatherIconPacks.installed(context)
        onPauseOrDispose { }
    }
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val id = withContext(Dispatchers.IO) { WeatherIconPacks.importFont(context, uri) }
            if (id == null) Toast.makeText(context, R.string.s_icons_font_invalid, Toast.LENGTH_LONG).show()
            else update { it.copy(iconPack = id, monoIcons = true) }
        }
    }
    val styles = buildList {
        add(IconStyle(WeatherIconPacks.BUILT_IN, false, stringResource(R.string.s_ap_icons_colour)))
        add(IconStyle(WeatherIconPacks.BUILT_IN, true, stringResource(R.string.s_ap_icons_mono)))
        packs.forEach { add(IconStyle(it.id, false, it.name)) }
        if (WeatherIconPacks.isFont(settings.iconPack)) add(IconStyle(settings.iconPack, true, stringResource(R.string.s_icons_font)))
    }
    // A pack that was uninstalled shows the built-in icons, so that is what's selected.
    val selected = styles.firstOrNull { it.pack == settings.iconPack && it.mono == settings.monoIcons }
        ?: styles.first { it.pack == WeatherIconPacks.BUILT_IN && it.mono == settings.monoIcons }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(stringResource(R.string.s_ap_icons), style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.height(12.dp))
            styles.forEachIndexed { i, st ->
                SettingsItemSurface(i, styles.size, onClick = { update { it.copy(iconPack = st.pack, monoIcons = st.mono) } }) {
                    Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(st.name, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            CompositionLocalProvider(LocalAppColors provides LocalAppColors.current.copy(monoIcons = st.mono, iconPack = st.pack)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SAMPLES.forEach { (code, day) -> WeatherIcon(code, day, Modifier.size(32.dp)) }
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        RadioButton(selected = st === selected, onClick = null, modifier = Modifier.padding(12.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            SettingsAction(
                stringResource(R.string.s_icons_find), stringResource(R.string.s_icons_find_sub),
                Icons.Rounded.Download, MaterialShapes.Cookie6Sided, 0, 2,
            ) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(FIND_PACKS_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            SettingsAction(
                stringResource(R.string.s_icons_font_import), stringResource(R.string.s_icons_font_import_sub),
                Icons.Rounded.FontDownload, MaterialShapes.Gem, 1, 2,
            ) { launchPicker(context) { pickFont.launch(arrayOf("*/*")) } }
        }
    }
}
