package dev.vis.weather.wear

import android.content.Context
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.Place
import dev.vis.weather.data.Prefs
import dev.vis.weather.ui.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The saved forecast for the watch's place, read without touching the network. */
class Saved(val place: Place, val forecast: Forecast, val fmt: Fmt, val now: Conditions) {
    companion object {
        private const val STALE_MS = 30 * 60_000L

        /**
         * For Tiles and complications, which must answer quickly. When the saved forecast is
         * older than half an hour, a background fetch is queued; it redraws them when it's done.
         */
        suspend fun load(context: Context, nowSec: Long = System.currentTimeMillis() / 1000): Saved? = withContext(Dispatchers.IO) {
            val prefs = Prefs(context)
            val place = prefs.currentPlace ?: return@withContext null
            val forecast = ForecastRepo.cached(context, place)
            if (forecast == null || System.currentTimeMillis() - forecast.fetchedAt > STALE_MS) Refresh.soon(context)
            forecast ?: return@withContext null
            Saved(place, forecast, Fmt(prefs.settings.value, forecast.zone), Conditions.of(forecast, nowSec))
        }
    }
}
