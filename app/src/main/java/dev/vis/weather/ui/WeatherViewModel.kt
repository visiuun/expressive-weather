package dev.vis.weather.ui

import dev.vis.weather.R
import dev.vis.weather.L
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.vis.weather.data.Coordinates
import dev.vis.weather.data.Forecast
import dev.vis.weather.data.LocationProvider
import dev.vis.weather.data.Place
import dev.vis.weather.data.Prefs
import dev.vis.weather.data.Settings
import dev.vis.weather.data.Updater
import dev.vis.weather.data.WeatherApi
import dev.vis.weather.data.WeatherLink
import dev.vis.weather.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val places: List<Place> = emptyList(),
    /** "current", a place key, or null when the user hasn't picked anything yet. */
    val selection: String? = null,
    val currentPlace: Place? = null,
    /** A place opened from a link. It's shown instead of [selection], until another place is chosen or the app restarts. */
    val linked: Place? = null,
    val forecast: Forecast? = null,
    val forecastKey: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val needsPermission: Boolean = false,
    /** The last refresh failed because there is no internet. */
    val offline: Boolean = false,
) {
    val usingCurrent get() = linked == null && selection == CURRENT
    val hasPlace get() = linked != null || selection != null
    val activePlace: Place?
        get() = linked ?: if (usingCurrent) currentPlace else places.firstOrNull { it.key == selection }

    companion object {
        const val CURRENT = "current"
    }
}

/** Where a widget tap should land once the app is open. */
/** Where a widget / notification tap should land. [open]: "alerts", "warnings", "friends", "wardrobe", "main", "metric:X", "day:N". */
data class WidgetNav(val metric: dev.vis.weather.ui.components.Metric?, val day: Int, val open: String? = null)

data class UpdateUi(
    val release: dev.vis.weather.data.Release? = null,
    val checking: Boolean = false,
    /** Download progress 0..1 while an update is being fetched. */
    val progress: Float? = null,
    val message: String? = null,
    val dismissed: Boolean = false,
)

data class SearchState(
    val query: String = "",
    val results: List<Place> = emptyList(),
    val searching: Boolean = false,
    /** [results] belong to [query], and not to what was typed before it. */
    val answered: Boolean = false,
    val error: String? = null,
    /** [query] is a position, and [results] only has that spot. */
    val position: Boolean = false,
    /** What OpenStreetMap found, or null when it wasn't asked. */
    val osm: List<Place>? = null,
    val osmSearching: Boolean = false,
    val osmError: String? = null,
)

class WeatherViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    val settings: StateFlow<Settings> = prefs.settings

    private val _state = MutableStateFlow(
        UiState(places = prefs.places, selection = prefs.selection, currentPlace = prefs.currentPlace)
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _search = MutableStateFlow(SearchState())
    val search: StateFlow<SearchState> = _search.asStateFlow()

    private val _nav = MutableStateFlow<WidgetNav?>(null)
    val nav: StateFlow<WidgetNav?> = _nav.asStateFlow()

    private val _update = MutableStateFlow(UpdateUi())
    val update: StateFlow<UpdateUi> = _update.asStateFlow()

    private var refreshJob: Job? = null
    private var searchJob: Job? = null
    private var osmJob: Job? = null

    init {
        showCached()
        if (_state.value.selection != null) refresh()
        if (settings.value.autoUpdate && System.currentTimeMillis() - prefs.lastUpdateCheck > 6 * 3600_000L) {
            checkForUpdate(manual = false)
        }
    }

    fun checkForUpdate(manual: Boolean = true) {
        if (_update.value.checking || _update.value.progress != null) return
        viewModelScope.launch {
            _update.update { it.copy(checking = true, message = null, dismissed = false) }
            try {
                val r = Updater.check()
                prefs.lastUpdateCheck = System.currentTimeMillis()
                _update.update {
                    it.copy(
                        checking = false, release = r,
                        message = if (r == null) L.s(R.string.m_update_latest, Updater.currentVersion) else L.s(R.string.m_update_available, r.version),
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _update.update { it.copy(checking = false, message = if (manual) L.s(R.string.m_update_check_failed) else null) }
            }
        }
    }

    fun installUpdate() {
        val r = _update.value.release ?: return
        val app = getApplication<Application>()
        if (!Updater.canInstall(app)) {
            _update.update { it.copy(message = L.s(R.string.m_update_allow_install)) }
            Updater.openInstallPermissionSettings(app)
            return
        }
        viewModelScope.launch {
            _update.update { it.copy(progress = 0f, message = null) }
            try {
                val apk = Updater.download(app, r) { p -> _update.update { it.copy(progress = p) } }
                Updater.install(app, apk)
                _update.update { it.copy(progress = null, message = L.s(R.string.m_update_installing, r.version)) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _update.update { it.copy(progress = null, message = L.s(R.string.m_update_failed, e.message ?: L.s(R.string.m_unknown_error))) }
            }
        }
    }

    private fun isOnline(): Boolean {
        val cm = getApplication<Application>().getSystemService(android.net.ConnectivityManager::class.java) ?: return true
        return cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    // ---- backup

    fun saveBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val ok = withContext(Dispatchers.IO) { runCatching { dev.vis.weather.data.Backup.write(app, prefs, uri) }.isSuccess }
            toast(if (ok) R.string.s_backup_saved else R.string.s_backup_save_failed)
        }
    }

    private val _restore = MutableStateFlow<dev.vis.weather.data.Backup.Contents?>(null)
    /** A backup that was opened and checked, waiting for the user to confirm. */
    val restore: StateFlow<dev.vis.weather.data.Backup.Contents?> = _restore.asStateFlow()

    fun openBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            val c = withContext(Dispatchers.IO) { dev.vis.weather.data.Backup.read(getApplication(), uri) }
            if (c == null) toast(R.string.s_backup_invalid) else _restore.value = c
        }
    }

    fun cancelRestore() { _restore.value = null }

    fun confirmRestore() {
        val c = _restore.value ?: return
        _restore.value = null
        val app = getApplication<Application>()
        val ok = runCatching { dev.vis.weather.data.Backup.restore(app, prefs, c) }.isSuccess
        dev.vis.weather.data.ForecastRepo.clearMemory()
        val places = prefs.places
        // Keep showing the same place if it's still there, else the first restored one.
        val selection = _state.value.selection.takeIf { s -> s == UiState.CURRENT || places.any { it.key == s } }
            ?: places.firstOrNull()?.key
        prefs.selection = selection
        _state.update { it.copy(places = places, selection = selection, linked = null, forecast = null, error = null) }
        showCached()
        if (selection != null) refresh()
        updateWidgets()
        toast(if (ok) R.string.s_backup_restored else R.string.s_backup_invalid)
    }

    private fun toast(res: Int) = android.widget.Toast.makeText(getApplication(), L.s(res), android.widget.Toast.LENGTH_LONG).show()

    fun dismissUpdate() = _update.update { it.copy(dismissed = true) }

    fun updateSettings(t: (Settings) -> Settings) {
        val before = settings.value
        prefs.updateSettings(t)
        if (settings.value.forecastModel != before.forecastModel || settings.value.localCorrection != before.localCorrection) {
            dev.vis.weather.data.ForecastRepo.clearMemory()
            refresh()
        }
        // The launcher icon is applied when the app goes to the background (MainActivity.onStop) so the
        // launcher doesn't refresh under the user; keep background work in step with the dynamic icon.
        if (settings.value.appIcon != before.appIcon) dev.vis.weather.alerts.AlertScheduler.sync(getApplication())
        updateWidgets()
    }

    private fun updateWidgets() {
        viewModelScope.launch { runCatching { WidgetUpdater.updateAll(getApplication()) } }
    }

    /** Opened from a widget: switch to its location, then jump to the tapped detail. */
    fun openFromWidget(placeKey: String?, metric: String?, day: Int) {
        val s = _state.value
        if (placeKey != null && (placeKey != s.selection || s.linked != null)) {
            if (placeKey == UiState.CURRENT) useCurrentLocation()
            else s.places.firstOrNull { it.key == placeKey }?.let { selectPlace(it) }
        }
        val m = dev.vis.weather.ui.components.Metric.entries.firstOrNull { it.name == metric }
        if (m != null || day >= 0) _nav.value = WidgetNav(m, day)
    }

    fun consumeNav() { _nav.value = null }

    /**
     * Opened from a link in another app. Its place is only shown: the saved places and the chosen one stay as they are,
     * so widgets and alerts don't move because of a link.
     */
    fun openLink(link: WeatherLink) {
        val place = link.place
        if (place != null) showLinked(place) else leaveLinked()
        _nav.value = WidgetNav(null, link.day ?: -1, "main".takeIf { link.day == null })
    }

    /** Back to the place chosen in the app. */
    private fun leaveLinked() {
        if (_state.value.linked == null) return
        _state.update { it.copy(linked = null, forecast = null, error = null) }
        showCached()
        refresh()
    }

    private fun showLinked(place: Place) {
        val s = _state.value
        if (s.linked?.key == place.key) return
        val known = s.places.firstOrNull { it.key == place.key }
        val shown = known ?: if (place.name.isEmpty()) place.copy(name = WeatherLink.coordinates(place)) else place
        _state.update { it.copy(linked = shown, forecast = null, error = null) }
        showCached()
        refresh()
        if (known != null || place.name.isNotEmpty()) return
        viewModelScope.launch {
            val named = WeatherApi.reverseOrNull(getApplication(), place.lat, place.lon) ?: return@launch
            _state.update { if (it.linked == shown) it.copy(linked = named) else it }
        }
    }

    /** Opened from a notification. */
    fun openFromNotification(open: String?, placeKey: String?) {
        val s = _state.value
        if (placeKey != null && (placeKey != s.selection || s.linked != null)) {
            if (placeKey == UiState.CURRENT) useCurrentLocation()
            else s.places.firstOrNull { it.key == placeKey }?.let { selectPlace(it) }
        }
        if (open == null) return
        val metric = open.removePrefix("metric:").takeIf { open.startsWith("metric:") }
            ?.let { m -> dev.vis.weather.ui.components.Metric.entries.firstOrNull { it.name == m } }
        val day = open.removePrefix("day:").takeIf { open.startsWith("day:") }?.toIntOrNull() ?: -1
        _nav.value = WidgetNav(metric, day, open.takeIf { metric == null && day < 0 })
    }

    private fun afterRefresh(place: Place, forecast: Forecast) {
        val app = getApplication<Application>()
        dev.vis.weather.data.ForecastRepo.remember(place, forecast)
        if (_state.value.linked != null) {
            // Only passing by: no statistics, ongoing notification or launcher icon for this place.
            viewModelScope.launch { runCatching { dev.vis.weather.alerts.WarningStore.refresh(app, place) } }
            return
        }
        runCatching { dev.vis.weather.data.Stats.record(app, place, forecast) }
        viewModelScope.launch {
            runCatching { dev.vis.weather.alerts.WarningStore.refresh(app, place) }
            val alerts = dev.vis.weather.alerts.AlertPrefs.get(app)
            if (alerts.config(dev.vis.weather.alerts.AlertType.ONGOING).enabled) {
                val key = if (_state.value.usingCurrent) UiState.CURRENT else place.key
                runCatching { dev.vis.weather.alerts.AlertEngine.showOngoing(app, forecast, key, place, settings.value) }
            }
            runCatching { dev.vis.weather.alerts.BackgroundHooks.afterRefresh(app, settings.value, forecast) }
        }
    }

    private fun showCached() {
        val place = _state.value.activePlace ?: return
        dev.vis.weather.alerts.WarningStore.get(getApplication(), place.key)
        viewModelScope.launch {
            val f = withContext(Dispatchers.Default) { dev.vis.weather.data.ForecastRepo.parseCache(getApplication(), place) }
            if (f != null) {
                // Another place may have been opened while this one was read.
                _state.update { if (it.forecast == null && it.activePlace?.key == place.key) it.copy(forecast = f, forecastKey = place.key) else it }
            }
        }
    }

    fun refreshIfStale() {
        val f = _state.value.forecast
        if (_state.value.hasPlace && !_state.value.loading &&
            (f == null || System.currentTimeMillis() - f.fetchedAt > 15 * 60_000)
        ) refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, offline = false) }
            try {
                val place: Place = if (_state.value.usingCurrent) {
                    resolveCurrentPlace() ?: return@launch
                } else {
                    _state.value.activePlace ?: run {
                        _state.update { it.copy(loading = false) }
                        return@launch
                    }
                }
                val forecast = dev.vis.weather.data.ForecastRepo.fetch(getApplication(), place)
                _state.update { it.copy(forecast = forecast, forecastKey = place.key, loading = false, error = null) }
                updateWidgets()
                afterRefresh(place, forecast)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        offline = e is java.net.UnknownHostException || !isOnline(),
                        error = when (e) {
                            is java.net.UnknownHostException -> L.s(R.string.m_err_no_internet)
                            is java.net.SocketTimeoutException -> L.s(R.string.m_err_timeout)
                            else -> e.message ?: L.s(R.string.m_err_generic)
                        },
                    )
                }
            }
        }
    }

    private suspend fun resolveCurrentPlace(): Place? {
        val app = getApplication<Application>()
        // The widget worker may have moved it while the app was closed.
        val previous = prefs.currentPlace ?: _state.value.currentPlace
        if (!LocationProvider.hasPermission(app)) {
            // Allowed "only this time", or taken back since: keep the last known place up to date.
            if (previous != null) return previous
            _state.update { it.copy(loading = false, needsPermission = true) }
            return null
        }
        _state.update { it.copy(needsPermission = false) }
        val place = LocationProvider.currentPlace(app, previous)
        if (place == null) {
            if (previous != null) return previous
            val msg = if (!LocationProvider.isLocationEnabled(app)) L.s(R.string.m_err_location_off)
            else L.s(R.string.m_err_location_failed)
            _state.update { it.copy(loading = false, error = msg) }
            return null
        }
        prefs.currentPlace = place
        _state.update { it.copy(currentPlace = place) }
        return place
    }

    fun useCurrentLocation() {
        prefs.selection = UiState.CURRENT
        _state.update { it.copy(selection = UiState.CURRENT, linked = null, forecast = null, error = null) }
        showCached()
        refresh()
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            useCurrentLocation()
        } else {
            _state.update {
                it.copy(needsPermission = true, error = L.s(R.string.m_err_permission_denied))
            }
        }
    }

    /** Opens a search result. */
    fun selectResult(place: Place) = if (place.name == WeatherLink.coordinates(place)) selectUnnamed(place) else selectPlace(place)

    fun selectPlace(place: Place) {
        val places = _state.value.places
        val newPlaces = if (places.none { it.key == place.key }) places + place else places
        prefs.places = newPlaces
        prefs.selection = place.key
        _state.update { it.copy(places = newPlaces, selection = place.key, linked = null, forecast = null, error = null) }
        showCached()
        refresh()
    }

    /** Saves and shows a spot picked on the map or by its coordinates. It's looked up after that, so it opens right away. */
    fun selectPosition(lat: Double, lon: Double) = selectUnnamed(unnamed(lat, lon))

    private fun unnamed(lat: Double, lon: Double) = Place("", "", lat, lon).let { it.copy(name = WeatherLink.coordinates(it)) }

    private fun selectUnnamed(place: Place) {
        selectPlace(place)
        viewModelScope.launch {
            val named = WeatherApi.reverseOrNull(getApplication(), place.lat, place.lon, exact = true) ?: return@launch
            replacePlace(place, named)
        }
    }

    /** Gives a saved place the name the user wants to see. */
    fun renamePlace(place: Place, name: String) {
        val clean = name.filterNot(Char::isISOControl).trim().take(80)
        if (clean.isNotEmpty() && clean != place.name) replacePlace(place, place.copy(name = clean))
    }

    /** Does nothing when [old] was removed or renamed in the meantime. */
    private fun replacePlace(old: Place, new: Place) {
        val places = _state.value.places
        if (old !in places) return
        val changed = places.map { if (it == old) new else it }
        prefs.places = changed
        _state.update { it.copy(places = changed) }
        updateWidgets()
    }

    fun removePlace(place: Place) {
        val newPlaces = _state.value.places.filter { it.key != place.key }
        prefs.places = newPlaces
        if (_state.value.selection == place.key) {
            val next = newPlaces.firstOrNull()?.key ?: (if (_state.value.currentPlace != null) UiState.CURRENT else null)
            prefs.selection = next
            _state.update { it.copy(places = newPlaces, selection = next, forecast = if (it.linked != null) it.forecast else null) }
            if (_state.value.linked != null) return
            showCached()
            if (next != null) refresh()
        } else {
            _state.update { it.copy(places = newPlaces) }
        }
    }

    fun movePlace(place: Place, delta: Int) {
        val list = _state.value.places.toMutableList()
        val i = list.indexOfFirst { it.key == place.key }
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        list.add(j, list.removeAt(i))
        prefs.places = list
        _state.update { it.copy(places = list) }
    }

    fun onQueryChange(q: String) {
        val code = q.trim().lowercase()
        if (code in dev.vis.weather.ui.game.CloudNineGame.codes) {
            _search.update { SearchState() }
            _nav.value = WidgetNav(null, -1, "game")
            return
        }
        dev.vis.weather.ui.theme.SecretThemes.unlock(getApplication(), q)?.let { theme ->
            _search.update { SearchState() }
            updateSettings { it.copy(secretTheme = theme.id) }
            android.widget.Toast.makeText(getApplication(), L.s(R.string.m_secret_theme_unlocked, theme.name), android.widget.Toast.LENGTH_LONG).show()
            return
        }
        searchJob?.cancel()
        osmJob?.cancel()
        if (q.isBlank()) {
            _search.value = SearchState(query = q)
            return
        }
        Coordinates.parse(q)?.let { (lat, lon) ->
            val spot = unnamed(lat, lon)
            _search.value = SearchState(query = q, results = listOf(spot), answered = true, position = true)
            searchJob = viewModelScope.launch {
                delay(1000) // the last digits may still be on their way
                val named = WeatherApi.reverseOrNull(getApplication(), lat, lon, exact = true) ?: return@launch
                _search.update { it.copy(results = listOf(named)) }
            }
            return
        }
        _search.update { SearchState(query = q, results = if (it.position) emptyList() else it.results) }
        searchJob = viewModelScope.launch {
            delay(350)
            _search.update { it.copy(searching = true) }
            try {
                val r = WeatherApi.search(q)
                _search.update { it.copy(results = r, searching = false, answered = true) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _search.update { it.copy(results = emptyList(), searching = false, error = L.s(R.string.m_search_failed)) }
            }
        }
    }

    /**
     * Asks OpenStreetMap for the place that was typed. With [onlyIfNothing], for the keyboard's search button, only when
     * the normal search finds nothing.
     */
    fun searchOsm(onlyIfNothing: Boolean = false) {
        val s = _search.value
        if (s.query.isBlank() || s.position || s.osm != null || osmJob?.isActive == true) return
        val normal = searchJob
        osmJob = viewModelScope.launch {
            normal?.join()
            val listed = _search.value.results
            if (onlyIfNothing && listed.isNotEmpty()) return@launch
            _search.update { it.copy(osmSearching = true, osmError = null) }
            try {
                val found = WeatherApi.searchOsm(s.query).filter { p -> listed.none { it.name == p.name && it.near(p) } }
                _search.update { it.copy(osm = found, osmSearching = false) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _search.update { it.copy(osmSearching = false, osmError = L.s(R.string.m_search_failed)) }
            }
        }
    }

    /** Within about 5 km: the two place lists put the same village on slightly different spots. */
    private fun Place.near(o: Place) = kotlin.math.abs(lat - o.lat) < 0.05 && kotlin.math.abs(lon - o.lon) < 0.05

    fun clearSearch() = onQueryChange("")
}
