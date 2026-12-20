package dev.vis.weather.wear

import android.app.Application
import dev.vis.weather.L
import dev.vis.weather.data.UserAgent

class WearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        L.init(this)
        UserAgent.value = "ExpressiveWeather/${BuildConfig.VERSION_NAME} (Wear OS; +https://github.com/visiuun/expressive-weather)"
        WatchSettings.sync(this)
    }
}
