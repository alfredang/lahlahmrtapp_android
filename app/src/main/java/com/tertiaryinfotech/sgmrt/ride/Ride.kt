package com.tertiaryinfotech.sgmrt.ride

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.tertiaryinfotech.sgmrt.data.LocationSource
import com.tertiaryinfotech.sgmrt.data.canUseLocation
import com.tertiaryinfotech.sgmrt.data.point
import com.tertiaryinfotech.sgmrt.model.RouteResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The ride in progress, from "Start journey" until it is ended. It belongs to the process rather than to a
 * screen: [RideService] keeps the process running with the phone locked, and the screens and the
 * notification both show this one state. Main thread only.
 */
@SuppressLint("StaticFieldLeak") // Holds the application context only.
object Ride {
    private val _journey = MutableStateFlow<JourneyTracker?>(null)
    val journey: StateFlow<JourneyTracker?> = _journey.asStateFlow()

    /** False when the ride cannot go on in the background: the alarm then only sounds with the app open. */
    private val _runsInBackground = MutableStateFlow(true)
    val runsInBackground: StateFlow<Boolean> = _runsInBackground.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var clock: Job? = null
    private var location: LocationSource? = null
    private var alarm: AlarmSound? = null

    fun start(context: Context, route: RouteResult) {
        if (_journey.value != null || route.stations.size < 2) return
        val app = context.applicationContext
        alarm = AlarmSound(app)
        _journey.value = JourneyTracker(route, now())
        clock = scope.launch {
            while (true) {
                delay(1_000)
                _journey.value?.let { moveTo(it.withTime(now())) }
            }
        }
        location = LocationSource(app, ::onFix).also { it.start(intervalMillis = 2_000) }
        // Android only lets a location service run with the location permission.
        _runsInBackground.value = app.canUseLocation() &&
            runCatching { ContextCompat.startForegroundService(app, Intent(app, RideService::class.java)) }.isSuccess
    }

    fun end() {
        stopFollowing()
        alarm?.stop()
        alarm = null
        _journey.value = null
    }

    private fun onFix(fix: Location) {
        // A cached position from before the ride says nothing about where the train is now.
        if (now() - fix.elapsedRealtimeNanos / 1_000_000 > 30_000) return
        val accuracy = if (fix.hasAccuracy()) fix.accuracy.toDouble() else Double.MAX_VALUE
        _journey.value?.let { moveTo(it.withFix(fix.point, accuracy, now())) }
    }

    private fun moveTo(next: JourneyTracker) {
        if (next === _journey.value) return
        _journey.value = next
        if (next.arrival == null) return
        stopFollowing()
        // Coming back to the app long after the ride should not set off the alarm.
        if (next.arrival == Arrival.CONFIRMED || now() - next.expectedArrival < 60_000) alarm?.start()
    }

    private fun stopFollowing() {
        clock?.cancel()
        clock = null
        location?.stop()
        location = null
    }

    fun now(): Long = SystemClock.elapsedRealtime()
}
