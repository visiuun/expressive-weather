package dev.vis.weather.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.vis.weather.R
import dev.vis.weather.data.Changelog
import dev.vis.weather.data.ChangelogEntry
import dev.vis.weather.ui.components.SettingsItemSurface
import dev.vis.weather.ui.components.SubScreen
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Settings → Updates → What's new: the changes in every version, newest first. */
@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val entries = remember { Changelog.load(context) }
    SubScreen(stringResource(R.string.s_changelog), onBack) { w ->
        items(entries, key = { it.version }) { entry -> Column(w) { VersionCard(entry) } }
    }
}

@Composable
private fun VersionCard(entry: ChangelogEntry) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    SettingsItemSurface(0, 1) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    entry.version, style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).alignByBaseline().semantics { heading() },
                )
                if (entry.date != null) {
                    Text(
                        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(entry.date),
                        style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            entry.sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (section.title != null) {
                        Text(section.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    section.lines.forEach { line ->
                        Row {
                            if (line.bullet) {
                                Text("•", style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.clearAndSetSemantics {})
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(inlineMarkdown(line.text), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

private val INLINE = Regex("""\*\*(.+?)\*\*|\*(.+?)\*|`(.+?)`""")

/** Renders the only inline Markdown the changelog uses: **bold**, *italic* and `code` (shown plain). */
private fun inlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var from = 0
    INLINE.findAll(text).forEach { m ->
        append(text.substring(from, m.range.first))
        val (bold, italic, code) = m.destructured
        when {
            bold.isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
            italic.isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic) }
            else -> append(code)
        }
        from = m.range.last + 1
    }
    append(text.substring(from))
}
