package com.tertiaryinfotech.sgmrt.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tertiaryinfotech.sgmrt.data.LTADataMallClient
import com.tertiaryinfotech.sgmrt.data.MRTNetwork
import com.tertiaryinfotech.sgmrt.data.RoutePlanner
import com.tertiaryinfotech.sgmrt.model.CrowdDensity
import com.tertiaryinfotech.sgmrt.model.RouteResult
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrainServiceAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JourneyPlannerUiState(
    val start: Station? = null,
    val end: Station? = null,
    val route: RouteResult? = null,
    val alerts: List<TrainServiceAlert> = emptyList(),
    val crowdDensity: List<CrowdDensity> = emptyList(),
    val errorMessage: String? = null,
    val isLoadingLiveData: Boolean = false,
)

class JourneyPlannerViewModel(application: Application) : AndroidViewModel(application) {
    val network = MRTNetwork()
    private val planner = RoutePlanner(network)
    private val client = LTADataMallClient(application)

    private val _uiState = MutableStateFlow(
        JourneyPlannerUiState(
            start = network.stations.firstOrNull { it.name == "Jurong East" },
            end = network.stations.firstOrNull { it.name == "Marina Bay" },
        )
    )
    val uiState: StateFlow<JourneyPlannerUiState> = _uiState.asStateFlow()

    init {
        calculateRoute(refreshLiveData = false)
        refreshLiveData()
    }

    fun setStart(station: Station) {
        _uiState.update { it.copy(start = station) }
    }

    fun setEnd(station: Station) {
        _uiState.update { it.copy(end = station) }
    }

    fun swapStations() {
        _uiState.update { it.copy(start = it.end, end = it.start) }
        calculateRoute()
    }

    fun calculateRoute(refreshLiveData: Boolean = true) {
        val state = _uiState.value
        val route = if (state.start != null && state.end != null) {
            planner.shortestRoute(state.start, state.end)
        } else {
            null
        }
        _uiState.update { it.copy(route = route) }
        if (refreshLiveData) refreshLiveData()
    }

    fun refreshLiveData() {
        val route = _uiState.value.route ?: return
        viewModelScope.launch {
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

    fun crowdForRoute(): List<CrowdDensity> = _uiState.value.crowdDensity.take(12)
}
