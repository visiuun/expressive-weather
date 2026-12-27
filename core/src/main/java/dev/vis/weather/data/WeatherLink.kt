package dev.vis.weather.data

import java.net.URLDecoder
import java.util.Locale

/**
 * A link from another app or a web page: `expressiveweather://open?lat=51.05&lon=3.72&name=Ghent&day=2`.
 * Every part is optional, but [place] needs both coordinates.
 */
data class WeatherLink(
    /** Where to show the weather, or null for the place chosen in the app. Its name is empty when the link has none. */
    val place: Place?,
    /** Days from today, or null for the main screen. */
    val day: Int?,
) {
    companion object {
        const val SCHEME = "expressiveweather"
        private const val MAX_NAME = 80

        /**
         * Reads [link], or returns null when it isn't one of ours or has a position that doesn't exist. Links come from
         * outside the app, so nothing in them is trusted; showing another place than the one asked for would mislead.
         */
        fun parse(link: String?): WeatherLink? {
            if (link == null || !link.substringBefore('?').trimEnd('/').equals("$SCHEME://open", ignoreCase = true)) return null
            val query = link.substringAfter('?', "").substringBefore('#').split('&').associate {
                it.substringBefore('=') to decode(it.substringAfter('=', ""))
            }
            val day = query["day"]?.toIntOrNull()?.takeIf { it >= 0 }
            if ("lat" !in query && "lon" !in query) return WeatherLink(null, day)
            val lat = query["lat"]?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 } ?: return null
            val lon = query["lon"]?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: return null
            val name = query["name"].orEmpty().filterNot(Char::isISOControl).trim().take(MAX_NAME)
            return WeatherLink(Place(name, "", lat, lon), day)
        }

        /** What to call a place without a name until it's looked up. */
        fun coordinates(place: Place): String = String.format(Locale.US, "%.3f, %.3f", place.lat, place.lon)

        private fun decode(value: String): String = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault("")
    }
}
