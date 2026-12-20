package dev.vis.weather.wear

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.LocationProvider
import dev.vis.weather.data.Place
import dev.vis.weather.data.Prefs
import dev.vis.weather.data.Settings
import dev.vis.weather.wear.tile.WeatherTileService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    /** No location access and no place from before. */
    data object NeedsPermission : WeatherUiState
    /** No location fix (or no data at all) and nothing cached to show. */
    data object NoLocation : WeatherUiState
    data class Ready(
        val place: Place,
        val forecast: Forecast,
        val settings: Settings,
        val refreshing: Boolean = false,
        /** The last refresh failed; [forecast] is older data. */
        val failed: Boolean = false,
    ) : WeatherUiState
}

private const val STALE_MS = 15 * 60_000L

class WeatherViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()
    private var job: Job? = null

    /** Show what's cached straight away, then find the place and update the forecast. */
    fun refresh(force: Boolean = false) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            val ctx = getApplication<Application>()
            val settings = prefs.settings.value
            val saved = prefs.currentPlace
            val shown = _state.value
            if (shown is WeatherUiState.Ready) {
                _state.value = shown.copy(refreshing = true)
            } else if (saved != null) {
                ForecastRepo.cached(ctx, saved)?.let { _state.value = WeatherUiState.Ready(saved, it, settings, refreshing = true) }
            }

            val hasLocation = LocationProvider.hasPermission(ctx)
            if (!hasLocation && saved == null) {
                _state.value = WeatherUiState.NeedsPermission
                return@launch
            }
            val place = (if (hasLocation) runCatching { LocationProvider.currentPlace(ctx, saved) }.getOrNull() else null) ?: saved
            if (place == null) {
                _state.value = WeatherUiState.NoLocation
                return@launch
            }
            if (place != saved) {
                prefs.currentPlace = place
                prefs.selection = "current"
            }
            val fresh = if (force) runCatching { ForecastRepo.fetch(ctx, place) }.getOrNull()
            else ForecastRepo.get(ctx, place, maxAgeMs = STALE_MS)
            val forecast = fresh ?: ForecastRepo.cached(ctx, place)
            _state.value = if (forecast == null) WeatherUiState.NoLocation
            else WeatherUiState.Ready(
                place, forecast, prefs.settings.value, refreshing = false,
                failed = System.currentTimeMillis() - forecast.fetchedAt > STALE_MS,
            )
            WeatherTileService.requestUpdate(ctx)
        }
    }

    fun setImperial(imperial: Boolean) {
        prefs.updateSettings { WatchSettings.withUnits(it, imperial) }
        _state.update { s -> if (s is WeatherUiState.Ready) s.copy(settings = prefs.settings.value) else s }
        WeatherTileService.requestUpdate(getApplication())
    }
}
