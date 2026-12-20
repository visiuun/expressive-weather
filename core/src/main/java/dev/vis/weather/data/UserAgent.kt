package dev.vis.weather.data

/**
 * The User-Agent sent to the weather services. A library module has no BuildConfig.VERSION_NAME,
 * so the app sets this at startup, before any request is made.
 */
object UserAgent {
    @Volatile
    var value: String = "ExpressiveWeather"
}
