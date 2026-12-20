package dev.vis.weather.wear

import android.app.Application
import androidx.work.Configuration
import dev.vis.weather.L
import dev.vis.weather.data.UserAgent

class WearApplication : Application(), Configuration.Provider {
    // WorkManager starts on first use with this configuration (its startup initializer is
    // removed in the manifest), so the refresh job also works where app startup doesn't run.
    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        L.init(this)
        UserAgent.value = "ExpressiveWeather/${BuildConfig.VERSION_NAME} (Wear OS; +https://github.com/visiuun/expressive-weather)"
        WatchSettings.sync(this)
        Refresh.schedule(this)
    }
}
