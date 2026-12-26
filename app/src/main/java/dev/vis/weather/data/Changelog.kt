package dev.vis.weather.data

import android.content.Context
import java.time.LocalDate

/** One version in the changelog, with its changes grouped under headings such as "New" and "Fixed". */
data class ChangelogEntry(val version: String, val date: LocalDate?, val sections: List<Section>) {
    data class Section(val title: String?, val lines: List<Line>)
    data class Line(val text: String, val bullet: Boolean)
}

/** Reads CHANGELOG.md from the project root, which the build copies into the app's assets. */
object Changelog {
    private const val ASSET = "CHANGELOG.md"
    private val VERSION = Regex("""^## (\S+)(?: \((\d{4}-\d{2}-\d{2})\))?\s*$""")

    fun load(context: Context): List<ChangelogEntry> =
        parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })

    fun parse(markdown: String): List<ChangelogEntry> {
        val entries = mutableListOf<ChangelogEntry>()
        var title: String? = null
        var lines = mutableListOf<ChangelogEntry.Line>()

        fun endSection() {
            if (lines.isNotEmpty()) {
                val last = entries.removeAt(entries.lastIndex)
                entries += last.copy(sections = last.sections + ChangelogEntry.Section(title, lines))
            }
            title = null
            lines = mutableListOf()
        }

        for (raw in markdown.lines()) {
            val line = raw.trim()
            val version = VERSION.find(line)
            when {
                version != null -> {
                    endSection()
                    val date = version.groupValues[2].takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    entries += ChangelogEntry(version.groupValues[1], date, emptyList())
                }
                // Everything above the first version is the file's own introduction.
                entries.isEmpty() || line.isEmpty() -> {}
                line.startsWith("### ") -> {
                    endSection()
                    title = line.removePrefix("### ")
                }
                line.startsWith("- ") -> lines += ChangelogEntry.Line(line.removePrefix("- "), bullet = true)
                else -> lines += ChangelogEntry.Line(line, bullet = false)
            }
        }
        endSection()
        return entries
    }
}
