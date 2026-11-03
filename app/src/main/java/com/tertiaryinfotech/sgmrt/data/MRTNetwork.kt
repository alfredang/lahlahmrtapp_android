package com.tertiaryinfotech.sgmrt.data

import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrackEdge

class MRTNetwork {
    val stations: List<Station>
    val adjacency: Map<String, List<TrackEdge>>
    val lineStations: Map<MRTLine, List<String>>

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
            "Telok Blangah", "HarbourFront"
        ))
        builder.add(MRTLine.CEL, listOf("Promenade", "Bayfront", "Marina Bay"))
        builder.add(MRTLine.DTL, listOf(
            "Bukit Panjang", "Cashew", "Hillview", "Hume", "Beauty World", "King Albert Park", "Sixth Avenue",
            "Tan Kah Kee", "Botanic Gardens", "Stevens", "Newton", "Little India", "Rochor", "Bugis",
            "Promenade", "Bayfront", "Downtown", "Telok Ayer", "Chinatown", "Fort Canning", "Bencoolen",
            "Jalan Besar", "Bendemeer", "Geylang Bahru", "Mattar", "MacPherson", "Ubi", "Kaki Bukit",
            "Bedok North", "Bedok Reservoir", "Tampines West", "Tampines", "Tampines East", "Upper Changi", "Expo"
        ))
        builder.add(MRTLine.TEL, listOf(
            "Woodlands North", "Woodlands", "Woodlands South", "Springleaf", "Lentor", "Mayflower", "Bright Hill",
            "Upper Thomson", "Caldecott", "Stevens", "Napier", "Orchard Boulevard", "Orchard", "Great World",
            "Havelock", "Outram Park", "Maxwell", "Shenton Way", "Marina Bay", "Gardens by the Bay",
            "Tanjong Rhu", "Katong Park", "Tanjong Katong", "Marine Parade", "Marine Terrace", "Siglap", "Bayshore"
        ))

        stations = builder.stationsByName.values.sortedBy { it.name }
        adjacency = builder.adjacency
        lineStations = builder.lineStations
    }
}

private class NetworkBuilder {
    val stationsByName = mutableMapOf<String, Station>()
    val adjacency = mutableMapOf<String, MutableList<TrackEdge>>()
    val lineStations = linkedMapOf<MRTLine, List<String>>()

    fun add(line: MRTLine, names: List<String>) {
        lineStations[line] = names
        names.forEach { name ->
            val existing = stationsByName[name]
            val lines = existing?.lines.orEmpty() + line
            stationsByName[name] = Station(id = stationId(name), name = name, lines = lines)
        }
        names.zipWithNext().forEach { (from, to) ->
            addEdge(from, to, line)
            addEdge(to, from, line)
        }
    }

    private fun addEdge(from: String, to: String, line: MRTLine) {
        val minutes = if (from == "Changi Airport" || to == "Changi Airport") 6 else 2
        adjacency.getOrPut(stationId(from)) { mutableListOf() }
            .add(TrackEdge(stationId(from), stationId(to), line, minutes))
    }
}

fun stationId(name: String): String = name.lowercase().replace(" ", "-")
