package dev.vis.weather.wear

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.vis.weather.alerts.Warning
import dev.vis.weather.alerts.WarningStore
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.ForecastModels
import dev.vis.weather.data.ForecastRepo
import dev.vis.weather.data.LocationProvider
import dev.vis.weather.data.Place
import dev.vis.weather.data.Prefs
import dev.vis.weather.data.Settings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.ensureActive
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
        /** Official warnings for [place], the most severe first. */
        val warnings: List<Warning> = emptyList(),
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
                ForecastRepo.cached(ctx, saved)?.let { _state.value = WeatherUiState.Ready(saved, it, settings, refreshing = true, warnings = savedWarnings(saved)) }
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
            // What's saved can still be from the model used before, when there was no connection for the new one.
            val otherModel = ForecastRepo.cached(ctx, place)?.let { it.model != ForecastModels.resolve(prefs.settings.value.forecastModel) } == true
            val fresh = if (force || otherModel) runCatching { ForecastRepo.fetch(ctx, place) }.getOrNull()
            else ForecastRepo.get(ctx, place, maxAgeMs = STALE_MS)
            ensureActive() // Another model was picked meanwhile
            val forecast = fresh ?: ForecastRepo.cached(ctx, place)
            _state.value = if (forecast == null) WeatherUiState.NoLocation
            else WeatherUiState.Ready(
                place, forecast, prefs.settings.value, refreshing = false,
                failed = System.currentTimeMillis() - forecast.fetchedAt > STALE_MS,
                warnings = savedWarnings(place),
            )
            Refresh.redraw(ctx)
            if (forecast != null) updateWarnings(place, force)
        }
    }

    private fun savedWarnings(place: Place) = WarningStore.get(getApplication(), place.key)?.warnings?.let(WarningStore::active).orEmpty()

    /** On its own, because some countries' warnings take a while to load. Without a connection the last ones stay. */
    private fun updateWarnings(place: Place, force: Boolean) {
        viewModelScope.launch {
            val warnings = WarningStore.refresh(getApplication(), place, maxAgeMs = if (force) 0 else STALE_MS)
            _state.update { s -> if (s is WeatherUiState.Ready && s.place == place) s.copy(warnings = warnings) else s }
        }
    }

    /** Forecast from another weather model ([ForecastModels]); the whole watch app uses it, Tiles and complications too. */
    fun setModel(id: String) {
        if (id == prefs.settings.value.forecastModel) return
        prefs.updateSettings { it.copy(forecastModel = id) }
        _state.update { s -> if (s is WeatherUiState.Ready) s.copy(settings = prefs.settings.value) else s }
        job?.cancel()
        refresh(force = true)
    }

    fun setImperial(imperial: Boolean) {
        prefs.updateSettings { WatchSettings.withUnits(it, imperial) }
        _state.update { s -> if (s is WeatherUiState.Ready) s.copy(settings = prefs.settings.value) else s }
        Refresh.redraw(getApplication())
    }
}
