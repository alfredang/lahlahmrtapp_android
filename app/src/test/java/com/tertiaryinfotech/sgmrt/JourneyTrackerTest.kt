package com.tertiaryinfotech.sgmrt

import com.tertiaryinfotech.sgmrt.data.GeoPoint
import com.tertiaryinfotech.sgmrt.data.stationCoordinates
import com.tertiaryinfotech.sgmrt.ride.Arrival
import com.tertiaryinfotech.sgmrt.ride.JourneyTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JourneyTrackerTest {
    private fun position(id: String) = stationCoordinates.getValue(id)

    /** Riding every route in full must sound the alarm at the destination and nowhere before it. */
    @Test
    fun alarmOnlySoundsAtTheDestination() {
        for ((from, to) in listOf(
            "Jurong East" to "Marina Bay", "Dhoby Ghaut" to "HarbourFront", "Bras Basah" to "Bencoolen",
            "Tampines" to "Sungei Bedok", "City Hall" to "Prince Edward Road", "Woodlands North" to "Bayfront",
        )) {
            var ride = JourneyTracker(route(from, to), 0)
            ride.route.stations.forEachIndexed { index, station ->
                assertNull("$from to $to: early at ${station.name}", ride.arrival)
                ride = ride.withFix(position(station.id), 40.0, ride.route.arrivals[index] * 60_000L)
            }
            assertEquals("$from to $to", Arrival.CONFIRMED, ride.arrival)
        }
    }

    @Test
    fun gpsCorrectsALateTrain() {
        val planned = JourneyTracker(route("Jurong East", "Marina Bay"), 0)
        // Ten minutes in, still at Jurong East.
        val now = 600_000L
        val ride = planned.withFix(position("jurong-east"), 30.0, now)
        assertEquals(0.0, ride.progress(now), 0.1)
        assertEquals(600_000.0, (ride.expectedArrival - planned.expectedArrival).toDouble(), 5_000.0)
        assertEquals(ride.route.stations[1].name, ride.nextStation(now))
    }

    @Test
    fun vagueAndFarFixesAreIgnored() {
        val ride = JourneyTracker(route("Jurong East", "Marina Bay"), 0)
            .withFix(position("marina-bay"), 1_500.0, 0)
            .withFix(GeoPoint(37.33, -122.03), 10.0, 0)
        assertNull(ride.arrival)
        assertEquals(0.0, ride.progress(0), 0.0)
    }

    @Test
    fun runningTimeStandsInForGps() {
        val ride = JourneyTracker(route("Bayshore", "Xilin"), 0)
        assertNull(ride.withTime(ride.expectedArrival - 1).arrival)
        val arrived = ride.withTime(ride.expectedArrival)
        assertEquals(Arrival.ESTIMATED, arrived.arrival)
        assertEquals(ride.route.estimatedMinutes.toDouble(), arrived.progress(0), 0.0)
    }
}
