package dev.vis.weather.data

/** Reads a position typed or pasted into the place search. */
object Coordinates {
    /** A number with its degrees sign and hemisphere, both optional: `23.1234`, `-3.7`, `23.1234° N`. */
    private const val DECIMAL = """([+-]?\d{1,3}(?:[.,]\d+)?)\s*°?\s*([NSEW])?"""

    /** Degrees, minutes and maybe seconds, as map apps copy them: `23°07'24.2"N`. */
    private const val DMS = """(\d{1,3})\s*°\s*(\d{1,2})\s*'\s*(?:(\d{1,2}(?:[.,]\d+)?)\s*"\s*)?([NSEW])"""

    private val decimalPair = Regex("""$DECIMAL(\s*[,;]\s*|\s+)$DECIMAL""")
    private val dmsPair = Regex("""$DMS\s*[,;]?\s*$DMS""")

    /** Latitude and longitude, or null when [text] isn't a position on Earth, so it's searched for as a name. */
    fun parse(text: String): Pair<Double, Double>? {
        val s = text.trim().removePrefix("geo:").removeSurrounding("(", ")").trim().uppercase()
            .replace('−', '-').replace('’', '\'').replace('′', '\'').replace('”', '"').replace('″', '"')
        dmsPair.matchEntire(s)?.groupValues?.let { g ->
            return position(degrees(g[1], g[2], g[3]) ?: return null, g[4], degrees(g[5], g[6], g[7]) ?: return null, g[8])
        }
        val (a, aSide, separator, b, bSide) = decimalPair.matchEntire(s)?.destructured ?: return null
        // "12 34" is more likely a house number or a postcode than a position.
        if (separator.isBlank() && (aSide.isEmpty() || bSide.isEmpty()) && !(isDecimal(a) && isDecimal(b))) return null
        return position(number(a), aSide, number(b), bSide)
    }

    private fun isDecimal(n: String) = '.' in n || ',' in n

    private fun number(n: String) = n.replace(',', '.').toDouble()

    private fun degrees(d: String, m: String, s: String): Double? {
        val minutes = m.toDouble()
        val seconds = if (s.isEmpty()) 0.0 else number(s)
        return if (minutes < 60 && seconds < 60) d.toDouble() + minutes / 60 + seconds / 3600 else null
    }

    private fun position(a: Double, aSide: String, b: Double, bSide: String): Pair<Double, Double>? {
        val swapped = aSide in listOf("E", "W") || bSide in listOf("N", "S")
        val (lat, latSide) = if (swapped) b to bSide else a to aSide
        val (lon, lonSide) = if (swapped) a to aSide else b to bSide
        if (latSide in listOf("E", "W") || lonSide in listOf("N", "S")) return null
        // "-23 S" says south twice.
        if (lat < 0 && latSide.isNotEmpty() || lon < 0 && lonSide.isNotEmpty()) return null
        val y = if (latSide == "S") -lat else lat
        val x = if (lonSide == "W") -lon else lon
        return if (y in -90.0..90.0 && x in -180.0..180.0) y to x else null
    }
}
