@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.vis.weather.ui

import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.vis.weather.L
import dev.vis.weather.R
import dev.vis.weather.data.AutoBackup
import dev.vis.weather.data.BackupEvery
import dev.vis.weather.ui.components.SettingsAction
import dev.vis.weather.ui.components.SettingsChoice
import dev.vis.weather.ui.components.SettingsGroup
import dev.vis.weather.ui.components.SettingsInfo
import dev.vis.weather.ui.components.SubScreen
import kotlinx.coroutines.launch

/** When the last automatic backup was, or why there is none. */
@Composable
internal fun autoBackupStatus(s: AutoBackup.State): String {
    val context = LocalContext.current
    return when {
        s.folder.isEmpty() -> stringResource(R.string.s_autobackup_sub)
        s.failed -> stringResource(R.string.s_autobackup_failed)
        s.lastOk == 0L -> stringResource(R.string.s_autobackup_never)
        else -> stringResource(
            R.string.s_autobackup_last,
            DateUtils.formatDateTime(context, s.lastOk, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH),
        )
    }
}

/** Settings → Automatic backup: the folder, how often, and how many to keep. */
@Composable
fun AutoBackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by remember { AutoBackup.state(context) }.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) AutoBackup.setFolder(context, uri)
    }
    val choose = {
        val tree = s.folder.takeIf { it.isNotEmpty() }?.let { Uri.parse(it) }
        val start = tree?.let { runCatching { DocumentsContract.buildDocumentUriUsingTree(it, DocumentsContract.getTreeDocumentId(it)) }.getOrNull() }
        launchPicker(context) { pickFolder.launch(start) }
    }
    SubScreen(stringResource(R.string.s_autobackup), onBack) { w ->
        item {
            SettingsGroup(null, w) {
                SettingsInfo(stringResource(R.string.s_autobackup), stringResource(R.string.s_autobackup_note), 0, 1)
            }
        }
        item {
            SettingsGroup(null, w) {
                SettingsAction(
                    stringResource(R.string.s_autobackup_folder),
                    if (s.folder.isEmpty()) stringResource(R.string.s_autobackup_folder_none) else AutoBackup.folderName(s),
                    Icons.Rounded.Folder, MaterialShapes.Cookie4Sided, 0, 3, onClick = choose,
                )
                SettingsChoice(
                    stringResource(R.string.s_autobackup_every), Icons.Rounded.Autorenew, MaterialShapes.Sunny, 1, 3,
                    BackupEvery.entries, if (s.folder.isEmpty()) BackupEvery.OFF else s.every,
                    {
                        L.s(
                            when (it) {
                                BackupEvery.OFF -> R.string.s_autobackup_off
                                BackupEvery.DAILY -> R.string.s_autobackup_daily
                                BackupEvery.WEEKLY -> R.string.s_autobackup_weekly
                                BackupEvery.CHANGE -> R.string.s_autobackup_change
                            },
                        )
                    },
                    subtitle = if (s.every == BackupEvery.CHANGE && s.folder.isNotEmpty()) stringResource(R.string.s_autobackup_change_sub) else null,
                ) { v ->
                    // There's nowhere to save to yet, so the folder comes first.
                    if (v == BackupEvery.OFF || s.folder.isNotEmpty()) AutoBackup.setEvery(context, v)
                    else {
                        AutoBackup.setEvery(context, v)
                        choose()
                    }
                }
                SettingsChoice(
                    stringResource(R.string.s_autobackup_keep), Icons.Rounded.Inventory2, MaterialShapes.Cookie6Sided, 2, 3,
                    AutoBackup.KEEP, s.keep, { it.toString() }, subtitle = stringResource(R.string.s_autobackup_keep_sub),
                ) { AutoBackup.setKeep(context, it) }
            }
        }
        if (s.folder.isNotEmpty()) item {
            SettingsGroup(null, w) {
                SettingsAction(
                    stringResource(R.string.s_autobackup_now), autoBackupStatus(s), Icons.Rounded.Save, MaterialShapes.Flower, 0, 1,
                ) {
                    if (!busy) scope.launch {
                        busy = true
                        val ok = AutoBackup.run(context)
                        busy = false
                        android.widget.Toast.makeText(context, if (ok) R.string.s_backup_saved else R.string.s_backup_save_failed, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
