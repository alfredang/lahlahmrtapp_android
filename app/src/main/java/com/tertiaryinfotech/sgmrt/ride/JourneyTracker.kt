package com.tertiaryinfotech.sgmrt.ride

import com.tertiaryinfotech.sgmrt.data.GeoPoint
import com.tertiaryinfotech.sgmrt.data.distanceTo
import com.tertiaryinfotech.sgmrt.data.offsetTo
import com.tertiaryinfotech.sgmrt.data.stationCoordinates
import com.tertiaryinfotech.sgmrt.model.RouteResult
import kotlin.math.abs
import kotlin.math.hypot

enum class Arrival {
    /** GPS places the rider at the destination. */
    CONFIRMED,

    /** No usable GPS: the running time says the train should be there. */
    ESTIMATED,
}

/**
 * Works out where the rider is along a route and when they reach the destination.
 *
 * A good GPS fix places the train on the route. Between fixes, and in tunnels where there are none, the train
 * moves on by the route's running times, so the ride never freezes and the alarm still has a time to go by.
 * All times are milliseconds on one steady clock. Keep it the same as JourneyTracker.swift on iOS.
 */
class JourneyTracker private constructor(
    val route: RouteResult,
    private val points: List<GeoPoint>,
    /** Minutes along the route at [anchorAt]. */
    private val anchor: Double,
    private val anchorAt: Long,
    val arrival: Arrival?,
) {
    constructor(route: RouteResult, startedAt: Long) :
        this(route, route.stations.map { stationCoordinates.getValue(it.id) }, 0.0, startedAt, null)

    private val total = route.estimatedMinutes.toDouble()
    val destination: String get() = route.stations.last().name

    /** When the train should reach the destination, going by the last known position. */
    val expectedArrival: Long get() = anchorAt + ((total - anchor) * 60_000).toLong()

    /** Minutes along the route, from 0 to the route's estimated minutes. */
    fun progress(at: Long): Double =
        if (arrival != null) total else minOf(total, anchor + maxOf(0L, at - anchorAt) / 60_000.0)

    /** The next station to call at. */
    fun nextStation(at: Long): String {
        val progress = progress(at)
        val index = route.arrivals.indexOfFirst { it > progress }
        return if (index < 0) destination else route.stations[index].name
    }

    /** Moves the train to a GPS fix. Vague fixes and fixes away from the route are ignored. */
    fun withFix(position: GeoPoint, accuracy: Double, at: Long): JourneyTracker {
        if (arrival != null || accuracy > WORST_ACCURACY) return this

        val distances = points.map { position.distanceTo(it) }
        if (distances.last() <= ARRIVAL_RADIUS && distances.last() == distances.min()) {
            return JourneyTracker(route, points, anchor, anchorAt, Arrival.CONFIRMED)
        }

        // The nearest place on the route. Where the route passes close to itself, the place nearer the
        // expected position wins.
        val expected = progress(at)
        var bestScore = Double.MAX_VALUE
        var bestDistance = Double.MAX_VALUE
        var bestMinutes = 0.0
        for (index in 0 until points.lastIndex) {
            val along = points[index].offsetTo(points[index + 1])
            val here = points[index].offsetTo(position)
            val lengthSquared = along.x * along.x + along.y * along.y
            val t = if (lengthSquared == 0.0) 0.0 else ((here.x * along.x + here.y * along.y) / lengthSquared).coerceIn(0.0, 1.0)
            val distance = hypot(here.x - along.x * t, here.y - along.y * t)
            val from = route.departures[index]
            val minutes = from + (route.arrivals[index + 1] - from) * t
            val score = distance + 20 * abs(minutes - expected)
            if (score < bestScore) {
                bestScore = score
                bestDistance = distance
                bestMinutes = minutes
            }
        }
        if (bestDistance > OFF_ROUTE_LIMIT) return this
        return JourneyTracker(route, points, bestMinutes, at, null)
    }

    /** The ride is finished once the running time is up without GPS saying so. */
    fun withTime(at: Long): JourneyTracker =
        if (arrival == null && at >= expectedArrival) JourneyTracker(route, points, anchor, anchorAt, Arrival.ESTIMATED) else this

    private companion object {
        /** Fixes vaguer than this many metres say too little about which station the rider is at. */
        const val WORST_ACCURACY = 300.0

        /** The alarm goes off this close to the destination, as the train pulls in. */
        const val ARRIVAL_RADIUS = 400.0

        /** Tracks bend away from the straight line between stations, but not by more than this. */
        const val OFF_ROUTE_LIMIT = 1_200.0
    }
}
