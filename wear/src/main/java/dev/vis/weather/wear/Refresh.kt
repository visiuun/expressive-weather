package dev.vis.weather.wear

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.Prefs
import dev.vis.weather.wear.complication.Complications
import dev.vis.weather.wear.tile.WeatherTileService
import java.util.concurrent.TimeUnit

/**
 * Keeps the saved forecast fresh for the Tiles and complications.
 *
 * Tiles and complications have to answer within a few seconds, so they only read the saved
 * forecast and never wait for the network. This job does the fetching in the background and
 * then asks them to redraw.
 */
object Refresh {
    private const val PERIODIC = "weather-refresh"
    private const val NOW = "weather-refresh-now"
    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<RefreshWorker>(30, TimeUnit.MINUTES).setConstraints(network).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Fetch once as soon as there is a network, unless a fetch is already waiting. */
    fun soon(context: Context) {
        val request = OneTimeWorkRequestBuilder<RefreshWorker>().setConstraints(network).build()
        WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.KEEP, request)
    }

    /** Ask every Tile and complication to redraw from the saved forecast. */
    fun redraw(context: Context) {
        WeatherTileService.requestUpdate(context)
        Complications.requestUpdate(context)
    }
}

class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val place = Prefs(applicationContext).currentPlace ?: return Result.success()
        runCatching { ForecastRepo.get(applicationContext, place, maxAgeMs = 15 * 60_000L) }
        Refresh.redraw(applicationContext)
        return Result.success()
    }
}
