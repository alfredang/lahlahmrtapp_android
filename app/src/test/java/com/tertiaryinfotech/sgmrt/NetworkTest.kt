package com.tertiaryinfotech.sgmrt

import com.tertiaryinfotech.sgmrt.data.MRTNetwork
import com.tertiaryinfotech.sgmrt.data.RoutePlanner
import com.tertiaryinfotech.sgmrt.data.TRANSFER_PENALTY
import com.tertiaryinfotech.sgmrt.data.stationCoordinates
import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.RouteResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val network = MRTNetwork()
private val planner = RoutePlanner(network)

internal fun route(from: String, to: String): RouteResult =
    planner.shortestRoute(network.stations.first { it.name == from }, network.stations.first { it.name == to })!!

private val RouteResult.names get() = stations.map { it.name }

class NetworkTest {
    /** LTA's own counts after the openings of 12 July and 26 December 2026. */
    @Test
    fun stationCounts() {
        val expected = mapOf(
            MRTLine.NSL to 27, MRTLine.EWL to 35, MRTLine.NEL to 17,
            MRTLine.CCL to 33, MRTLine.DTL to 37, MRTLine.TEL to 29,
        )
        assertEquals(expected, network.lineStations.mapValues { it.value.size })
        assertEquals(149, network.stations.size)
    }

    @Test
    fun everyStationHasAPositionAndIsReachable() = network.stations.forEach { station ->
        assertTrue(station.name, station.id in stationCoordinates)
        assertEquals(station.name, route("Jurong East", station.name).names.last())
    }

    @Test
    fun circleLineRunsThroughTheNewStations() {
        val ride = route("Telok Blangah", "Bayfront")
        assertEquals(0, ride.transferCount)
        assertEquals(
            listOf("Telok Blangah", "HarbourFront", "Keppel", "Cantonment", "Prince Edward Road", "Marina Bay", "Bayfront"),
            ride.names,
        )
    }

    @Test
    fun circleLineSpurNeedsAChangeAtPromenadeForBayfrontOnly() {
        assertEquals(0, route("Stadium", "Bayfront").transferCount)
        assertEquals(0, route("Esplanade", "Stadium").transferCount)
        val spur = route("Esplanade", "Bayfront")
        assertEquals(1, spur.transferCount)
        assertEquals("Promenade", spur.steps.first().stations.last().name)
    }

    @Test
    fun newEasternStations() {
        assertEquals(listOf("Expo", "Xilin", "Sungei Bedok"), route("Expo", "Sungei Bedok").names)
        val ride = route("Bayshore", "Xilin")
        assertEquals(listOf("Bayshore", "Bedok South", "Sungei Bedok", "Xilin"), ride.names)
        assertEquals(1, ride.transferCount)
    }

    @Test
    fun timesAddUp() {
        for ((from, to) in listOf("Tuas Link" to "Changi Airport", "Woodlands North" to "Punggol Coast", "Bras Basah" to "Xilin")) {
            val ride = route(from, to)
            assertEquals(ride.estimatedMinutes, ride.arrivals.last())
            assertEquals(ride.stations.size, ride.arrivals.size)
            assertEquals(ride.estimatedMinutes, ride.steps.sumOf { it.minutes } + TRANSFER_PENALTY * ride.transferCount)
        }
    }
}
