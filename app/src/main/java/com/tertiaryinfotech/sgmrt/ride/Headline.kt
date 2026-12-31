package com.tertiaryinfotech.sgmrt.ride

import kotlin.math.ceil

data class Headline(val title: String, val detail: String)

/** What the rider needs to know right now, for the screen and the notification. */
fun headline(journey: JourneyTracker, at: Long): Headline {
    val destination = journey.destination
    return when (journey.arrival) {
        Arrival.CONFIRMED -> Headline("You have reached $destination", "Time to get off the train.")
        Arrival.ESTIMATED -> Headline("You should be at $destination now", "Check the station sign before you get off.")
        null -> {
            val next = journey.nextStation(at)
            val minutes = maxOf(1, ceil(journey.route.estimatedMinutes - journey.progress(at)).toInt())
            Headline(
                if (next == destination) "Next stop: $next. Get ready" else "Next stop: $next",
                "About $minutes min to $destination",
            )
        }
    }
}
