package com.tertiaryinfotech.sgmrt.data

import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.RouteResult
import com.tertiaryinfotech.sgmrt.model.RouteStep
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrackEdge
import java.util.PriorityQueue

/** Minutes to change trains. */
const val TRANSFER_PENALTY = 4

class RoutePlanner(private val network: MRTNetwork) {
    private val stationsById = network.stations.associateBy { it.id }

    fun shortestRoute(origin: Station, destination: Station): RouteResult? {
        if (origin.id == destination.id) {
            return RouteResult(listOf(origin), emptyList(), 0, 0, listOf(0), listOf(0))
        }

        // Dijkstra over track edges, not stations: whether you must change trains depends on where you came from.
        val frontier = PriorityQueue<Pair<TrackEdge, Int>>(compareBy { it.second })
        val best = mutableMapOf<TrackEdge, Int>()
        val previous = mutableMapOf<TrackEdge, TrackEdge>()
        network.adjacency[origin.id].orEmpty().forEach { edge ->
            best[edge] = edge.minutes
            frontier += edge to edge.minutes
        }

        var last: TrackEdge? = null
        while (frontier.isNotEmpty()) {
            val (current, cost) = frontier.remove()
            if (cost != best[current]) continue
            if (current.to == destination.id) {
                last = current
                break
            }
            for (edge in network.adjacency[current.to].orEmpty()) {
                if (edge.to == current.from) continue
                val nextCost = cost + edge.minutes + if (mustChange(current, edge)) TRANSFER_PENALTY else 0
                if (nextCost < best.getOrDefault(edge, Int.MAX_VALUE)) {
                    best[edge] = nextCost
                    previous[edge] = current
                    frontier += edge to nextCost
                }
            }
        }

        val end = last ?: return null
        val edges = generateSequence(end) { previous[it] }.toList().asReversed()
        return makeResult(origin, edges, best.getValue(end))
    }

    /** True when the rider has to leave the train between two edges that meet at a station. */
    private fun mustChange(first: TrackEdge, second: TrackEdge): Boolean {
        if (first.line != second.line) return true
        // Circle Line trains from Dhoby Ghaut run through Promenade towards Nicoll Highway only, so the
        // Bayfront side needs a change at Promenade although it is the same line.
        return first.line == MRTLine.CCL && first.to == "promenade" &&
            setOf(first.from, second.to) == setOf("esplanade", "bayfront")
    }

    private fun makeResult(origin: Station, edges: List<TrackEdge>, minutes: Int): RouteResult {
        val stations = listOf(origin) + edges.map { stationsById.getValue(it.to) }
        val steps = mutableListOf<RouteStep>()
        val arrivals = mutableListOf(0)
        val departures = mutableListOf(0)
        var stepStart = 0
        var stepMinutes = 0

        edges.forEachIndexed { index, edge ->
            stepMinutes += edge.minutes
            val arrival = departures[index] + edge.minutes
            val changes = index + 1 < edges.size && mustChange(edge, edges[index + 1])
            arrivals += arrival
            departures += if (changes) arrival + TRANSFER_PENALTY else arrival
            if (changes || index + 1 == edges.size) {
                steps += RouteStep(edge.line, stations.subList(stepStart, index + 2), stepMinutes)
                stepStart = index + 1
                stepMinutes = 0
            }
        }
        return RouteResult(stations, steps, minutes, steps.size - 1, arrivals, departures)
    }
}
