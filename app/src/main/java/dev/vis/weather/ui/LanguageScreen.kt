@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.vis.weather.R
import dev.vis.weather.data.AppLanguage
import dev.vis.weather.data.Updater
import dev.vis.weather.ui.components.SettingsAction
import dev.vis.weather.ui.components.SettingsGroup
import dev.vis.weather.ui.components.SettingsItemSurface
import dev.vis.weather.ui.components.SubScreen

/** Settings → Language: the phone's language, or one of the app's own, and where to ask for another. */
@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val activity = LocalActivity.current ?: return
    val chosen = AppLanguage.chosen(activity)
    SubScreen(stringResource(R.string.s_language), onBack) { w ->
        item {
            SettingsGroup(null, w) {
                LanguageRow(
                    stringResource(R.string.s_language_system), AppLanguage.name(AppLanguage.system(activity)), chosen == null, 0, 1,
                ) { if (chosen != null) AppLanguage.choose(activity, null) }
            }
        }
        item {
            val languages = AppLanguage.all
            SettingsGroup(null, w.selectableGroup()) {
                languages.forEachIndexed { i, l ->
                    val selected = chosen?.language == l.language
                    LanguageRow(AppLanguage.name(l), null, selected, i, languages.size) { if (!selected) AppLanguage.choose(activity, l) }
                }
            }
        }
        item {
            SettingsGroup(null, w) {
                SettingsAction(
                    stringResource(R.string.s_language_request), stringResource(R.string.s_language_request_sub),
                    Icons.Rounded.Translate, MaterialShapes.Cookie6Sided, 0, 1,
                ) {
                    val url = Updater.REPO_URL + "/issues/new?template=language_request.yml"
                    runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(name: String, subtitle: String?, selected: Boolean, index: Int, count: Int, onClick: () -> Unit) {
    SettingsItemSurface(index, count, onClick = onClick) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp).semantics { this.selected = selected; role = Role.RadioButton },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(12.dp))
        }
    }
}
