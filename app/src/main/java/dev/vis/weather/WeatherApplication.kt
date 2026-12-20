package dev.vis.weather

import android.app.Application
import dev.vis.weather.data.Updater
import dev.vis.weather.data.UserAgent

class WeatherApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        L.init(this)
        UserAgent.value = "ExpressiveWeather/${BuildConfig.VERSION_NAME} (+${Updater.REPO_URL})"
    }
}
