package com.tertiaryinfotech.sgmrt.data

import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.RouteResult
import com.tertiaryinfotech.sgmrt.model.RouteStep
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrackEdge

class RoutePlanner(private val network: MRTNetwork) {
    private val transferPenalty = 4

    fun shortestRoute(origin: Station, destination: Station): RouteResult? {
        if (origin.id == destination.id) {
            return RouteResult(listOf(origin), emptyList(), 0, 0)
        }

        val frontier = mutableListOf(State(origin.id, null, 0))
        val best = mutableMapOf(StateKey(origin.id, null) to 0)
        val previous = mutableMapOf<StateKey, Pair<StateKey, TrackEdge>>()
        var finalKey: StateKey? = null

        while (frontier.isNotEmpty()) {
            frontier.sortBy { it.cost }
            val current = frontier.removeAt(0)
            val currentKey = StateKey(current.stationId, current.line)
            if (current.cost != best[currentKey]) continue

            if (current.stationId == destination.id) {
                finalKey = currentKey
                break
            }

            network.adjacency[current.stationId].orEmpty().forEach { edge ->
                val penalty = if (current.line == null || current.line == edge.line) 0 else transferPenalty
                val nextCost = current.cost + edge.minutes + penalty
                val nextKey = StateKey(edge.to, edge.line)
                if (nextCost < best.getOrDefault(nextKey, Int.MAX_VALUE)) {
                    best[nextKey] = nextCost
                    previous[nextKey] = currentKey to edge
                    frontier += State(edge.to, edge.line, nextCost)
                }
            }
        }

        val key = finalKey ?: return null
        val minutes = best[key] ?: return null
        val edges = reconstructEdges(key, previous)
        val stationLookup = network.stations.associateBy { it.id }
        val routeStations = listOf(origin) + edges.mapNotNull { stationLookup[it.to] }
        val steps = makeSteps(edges, routeStations)
        return RouteResult(routeStations, steps, minutes, maxOf(0, steps.size - 1))
    }

    private fun reconstructEdges(
        finalKey: StateKey,
        previous: Map<StateKey, Pair<StateKey, TrackEdge>>,
    ): List<TrackEdge> {
        var key = finalKey
        val edges = mutableListOf<TrackEdge>()
        while (previous[key] != null) {
            val item = previous.getValue(key)
            edges += item.second
            key = item.first
        }
        return edges.asReversed()
    }

    private fun makeSteps(edges: List<TrackEdge>, routeStations: List<Station>): List<RouteStep> {
        if (edges.isEmpty()) return emptyList()
        val steps = mutableListOf<RouteStep>()
        var currentLine = edges.first().line
        var currentStations = mutableListOf(routeStations.first())
        var currentMinutes = 0

        edges.forEachIndexed { index, edge ->
            val nextStation = routeStations[index + 1]
            if (edge.line != currentLine) {
                steps += RouteStep(currentLine, currentStations, currentMinutes)
                currentLine = edge.line
                currentStations = mutableListOf(routeStations[index])
                currentMinutes = 0
            }
            currentStations += nextStation
            currentMinutes += edge.minutes
        }

        steps += RouteStep(currentLine, currentStations, currentMinutes)
        return steps
    }
}

private data class State(val stationId: String, val line: MRTLine?, val cost: Int)
private data class StateKey(val stationId: String, val line: MRTLine?)
