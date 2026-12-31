package com.tertiaryinfotech.sgmrt.data

import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrackEdge
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The MRT network as open to passengers on 26 December 2026: the Circle Line loop (12 July 2026) and
 * Bedok South, Sungei Bedok and Xilin (26 December 2026) are included. Keep it the same as MRTNetwork.swift on iOS.
 */
class MRTNetwork {
    val stations: List<Station>
    val adjacency: Map<String, List<TrackEdge>>
    /** Stations in running order for each line. The Changi Airport branch is part of the East West Line. */
    val lineStations: Map<MRTLine, List<Station>>
    /** Each line's track as station ids, for drawing. The Circle Line passes Promenade twice, closing its loop. */
    val tracks: List<Pair<MRTLine, List<String>>>

    init {
        val builder = NetworkBuilder()
        builder.add(MRTLine.EWL, listOf(
            "Pasir Ris", "Tampines", "Simei", "Tanah Merah", "Bedok", "Kembangan", "Eunos", "Paya Lebar",
            "Aljunied", "Kallang", "Lavender", "Bugis", "City Hall", "Raffles Place", "Tanjong Pagar",
            "Outram Park", "Tiong Bahru", "Redhill", "Queenstown", "Commonwealth", "Buona Vista", "Dover",
            "Clementi", "Jurong East", "Chinese Garden", "Lakeside", "Boon Lay", "Pioneer", "Joo Koon",
            "Gul Circle", "Tuas Crescent", "Tuas West Road", "Tuas Link"
        ))
        builder.add(MRTLine.CGL, listOf("Tanah Merah", "Expo", "Changi Airport"))
        builder.add(MRTLine.NSL, listOf(
            "Jurong East", "Bukit Batok", "Bukit Gombak", "Choa Chu Kang", "Yew Tee", "Kranji", "Marsiling",
            "Woodlands", "Admiralty", "Sembawang", "Canberra", "Yishun", "Khatib", "Yio Chu Kang",
            "Ang Mo Kio", "Bishan", "Braddell", "Toa Payoh", "Novena", "Newton", "Orchard", "Somerset",
            "Dhoby Ghaut", "City Hall", "Raffles Place", "Marina Bay", "Marina South Pier"
        ))
        builder.add(MRTLine.NEL, listOf(
            "HarbourFront", "Outram Park", "Chinatown", "Clarke Quay", "Dhoby Ghaut", "Little India",
            "Farrer Park", "Boon Keng", "Potong Pasir", "Woodleigh", "Serangoon", "Kovan", "Hougang",
            "Buangkok", "Sengkang", "Punggol", "Punggol Coast"
        ))
        builder.add(MRTLine.CCL, listOf(
            "Dhoby Ghaut", "Bras Basah", "Esplanade", "Promenade", "Nicoll Highway", "Stadium", "Mountbatten",
            "Dakota", "Paya Lebar", "MacPherson", "Tai Seng", "Bartley", "Serangoon", "Lorong Chuan",
            "Bishan", "Marymount", "Caldecott", "Botanic Gardens", "Farrer Road", "Holland Village",
            "Buona Vista", "one-north", "Kent Ridge", "Haw Par Villa", "Pasir Panjang", "Labrador Park",
            "Telok Blangah", "HarbourFront", "Keppel", "Cantonment", "Prince Edward Road", "Marina Bay",
            "Bayfront", "Promenade"
        ))
        builder.add(MRTLine.DTL, listOf(
            "Bukit Panjang", "Cashew", "Hillview", "Hume", "Beauty World", "King Albert Park", "Sixth Avenue",
            "Tan Kah Kee", "Botanic Gardens", "Stevens", "Newton", "Little India", "Rochor", "Bugis",
            "Promenade", "Bayfront", "Downtown", "Telok Ayer", "Chinatown", "Fort Canning", "Bencoolen",
            "Jalan Besar", "Bendemeer", "Geylang Bahru", "Mattar", "MacPherson", "Ubi", "Kaki Bukit",
            "Bedok North", "Bedok Reservoir", "Tampines West", "Tampines", "Tampines East", "Upper Changi", "Expo",
            "Xilin", "Sungei Bedok"
        ))
        builder.add(MRTLine.TEL, listOf(
            "Woodlands North", "Woodlands", "Woodlands South", "Springleaf", "Lentor", "Mayflower", "Bright Hill",
            "Upper Thomson", "Caldecott", "Stevens", "Napier", "Orchard Boulevard", "Orchard", "Great World",
            "Havelock", "Outram Park", "Maxwell", "Shenton Way", "Marina Bay", "Gardens by the Bay",
            "Tanjong Rhu", "Katong Park", "Tanjong Katong", "Marine Parade", "Marine Terrace", "Siglap", "Bayshore",
            "Bedok South", "Sungei Bedok"
        ))

        stations = builder.stationsByName.values.sortedBy { it.name }
        adjacency = builder.adjacency
        lineStations = builder.lineOrder.mapValues { (_, names) -> names.map(builder.stationsByName::getValue) }
        tracks = builder.tracks
    }
}

private class NetworkBuilder {
    val stationsByName = mutableMapOf<String, Station>()
    val adjacency = mutableMapOf<String, MutableList<TrackEdge>>()
    val lineOrder = sortedMapOf<MRTLine, Set<String>>()
    val tracks = mutableListOf<Pair<MRTLine, List<String>>>()

    fun add(line: MRTLine, names: List<String>) {
        tracks += line to names.map(::stationId)
        val owner = if (line == MRTLine.CGL) MRTLine.EWL else line
        lineOrder[owner] = lineOrder[owner].orEmpty() + names
        names.forEach { name ->
            val lines = stationsByName[name]?.lines.orEmpty() + line
            stationsByName[name] = Station(id = stationId(name), name = name, lines = lines)
        }
        names.zipWithNext().forEach { (from, to) ->
            addEdge(stationId(from), stationId(to), line)
            addEdge(stationId(to), stationId(from), line)
        }
    }

    private fun addEdge(from: String, to: String, line: MRTLine) {
        adjacency.getOrPut(from) { mutableListOf() }.add(TrackEdge(from, to, line, minutes(from, to)))
    }

    /**
     * Running time including the stop: about 2 minutes between city stations, more on the long gaps
     * (Yio Chu Kang to Khatib, Expo to Changi Airport).
     */
    private fun minutes(from: String, to: String): Int {
        val metres = stationCoordinates.getValue(from).distanceTo(stationCoordinates.getValue(to))
        return max(2, (0.5 + 1.2 * metres / 1000).roundToInt())
    }
}

fun stationId(name: String): String = name.lowercase().replace(" ", "-")
