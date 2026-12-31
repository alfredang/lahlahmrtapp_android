package com.tertiaryinfotech.sgmrt.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tertiaryinfotech.sgmrt.data.LTADataMallClient
import com.tertiaryinfotech.sgmrt.data.LocationSource
import com.tertiaryinfotech.sgmrt.data.MRTNetwork
import com.tertiaryinfotech.sgmrt.data.RoutePlanner
import com.tertiaryinfotech.sgmrt.data.canUseLocation
import com.tertiaryinfotech.sgmrt.data.distanceTo
import com.tertiaryinfotech.sgmrt.data.point
import com.tertiaryinfotech.sgmrt.data.stationCoordinates
import com.tertiaryinfotech.sgmrt.model.CrowdDensity
import com.tertiaryinfotech.sgmrt.model.RouteResult
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrainServiceAlert
import com.tertiaryinfotech.sgmrt.ride.Ride
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NearestStation(val station: Station, val metres: Double)

data class JourneyPlannerUiState(
    val start: Station? = null,
    val end: Station? = null,
    val route: RouteResult? = null,
    /** True while the start station follows GPS; false once the rider picks one. */
    val startFollowsLocation: Boolean = true,
    val nearest: NearestStation? = null,
    val alerts: List<TrainServiceAlert> = emptyList(),
    val crowdDensity: List<CrowdDensity> = emptyList(),
    val errorMessage: String? = null,
    val isLoadingLiveData: Boolean = false,
) {
    val startIsNearest: Boolean get() = startFollowsLocation && nearest != null && nearest.station == start
}

class JourneyPlannerViewModel(application: Application) : AndroidViewModel(application) {
    val network = MRTNetwork()
    private val planner = RoutePlanner(network)
    private val client = LTADataMallClient(application)
    private val location = LocationSource(application, ::onFix)
    private val preferences = application.getSharedPreferences("planner", Application.MODE_PRIVATE)
    private var liveData: Job? = null

    private val _uiState = MutableStateFlow(JourneyPlannerUiState())
    val uiState: StateFlow<JourneyPlannerUiState> = _uiState.asStateFlow()

    init {
        // The app may have been closed and opened again during a ride.
        val ride = Ride.journey.value?.route
        setStations(
            start = ride?.stations?.first() ?: network.stations.first { it.name == "Jurong East" },
            end = ride?.stations?.last() ?: network.stations.first { it.name == "Marina Bay" },
        )
    }

    // Choosing stations

    fun chooseStart(station: Station) = setStations(station, _uiState.value.end, followLocation = false)

    fun chooseEnd(station: Station) = setStations(_uiState.value.start, station)

    fun swapStations() = _uiState.value.let { setStations(it.end, it.start, followLocation = false) }

    private fun setStations(start: Station?, end: Station?, followLocation: Boolean = _uiState.value.startFollowsLocation) {
        val route = if (start != null && end != null) planner.shortestRoute(start, end) else null
        _uiState.update { it.copy(start = start, end = end, route = route, startFollowsLocation = followLocation) }
        refreshLiveData()
    }

    // Location

    /** The location question is asked once by itself; after that only when the rider taps the location button. */
    fun shouldAskForLocation(): Boolean {
        if (getApplication<Application>().canUseLocation() || preferences.getBoolean(ASKED, false)) return false
        preferences.edit().putBoolean(ASKED, true).apply()
        return true
    }

    /** Follows the rider while the app is on screen. */
    fun startLocation() = location.start(intervalMillis = 5_000)

    fun stopLocation() = location.stop()

    /** Goes back to filling the start with the nearest station. */
    fun useNearestStart() {
        _uiState.update { it.copy(startFollowsLocation = true) }
        startLocation()
        fillStartFromLocation()
    }

    private fun onFix(fix: Location) {
        val (id, metres) = stationCoordinates.mapValues { fix.point.distanceTo(it.value) }.minBy { it.value }
        val nearest = if (metres > FARTHEST_METRES) null else NearestStation(network.stations.first { it.id == id }, metres)
        _uiState.update { it.copy(nearest = nearest) }
        fillStartFromLocation()
    }

    private fun fillStartFromLocation() {
        val state = _uiState.value
        val nearest = state.nearest?.station ?: return
        if (!state.startFollowsLocation || Ride.journey.value != null || nearest == state.start) return
        // Already at the destination: plan the way back instead of a trip to nowhere.
        setStations(nearest, if (nearest == state.end) state.start else state.end)
    }

    // Ride

    fun startJourney() {
        _uiState.value.route?.let { Ride.start(getApplication(), it) }
    }

    fun endJourney() {
        Ride.end()
        fillStartFromLocation()
    }

    // Live data

    fun refreshLiveData() {
        val route = _uiState.value.route ?: return
        if (!client.hasKey) return
        liveData?.cancel()
        liveData = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLiveData = true, errorMessage = null) }
            // Each request is caught on its own: a failed live-data call (offline, DNS, HTTP
            // error) must never take the app down — route estimates work without it.
            val alerts = runCatching { client.fetchTrainServiceAlerts() }
            val routeLines = route.steps.map { it.line }.toSet().take(3)
            val crowds = routeLines.flatMap { line ->
                runCatching { client.fetchCrowdDensity(line) }.getOrDefault(emptyList())
            }
            _uiState.update {
                it.copy(
                    alerts = alerts.getOrDefault(emptyList()),
                    crowdDensity = crowds,
                    errorMessage = if (alerts.isFailure) {
                        "Live service data could not be loaded. Route estimates are still available."
                    } else {
                        null
                    },
                    isLoadingLiveData = false,
                )
            }
        }
    }

    val hasLiveData: Boolean get() = client.hasKey

    private companion object {
        const val ASKED = "asked_for_location"

        /** Beyond this the rider is not in Singapore, so no station is "nearest". */
        const val FARTHEST_METRES = 10_000.0
    }
}
