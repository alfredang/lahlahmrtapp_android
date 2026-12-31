package com.tertiaryinfotech.sgmrt.model

import androidx.compose.ui.graphics.Color

enum class MRTLine(
    val code: String,
    val displayName: String,
    val tint: Color,
) {
    NSL("NSL", "North South Line", Color(0xFFD11F2A)),
    EWL("EWL", "East West Line", Color(0xFF058C38)),
    CGL("CGL", "Changi Airport Branch", Color(0xFF058C38)),
    NEL("NEL", "North East Line", Color(0xFF8D31B8)),
    CCL("CCL", "Circle Line", Color(0xFFE88C14)),
    DTL("DTL", "Downtown Line", Color(0xFF0547AD)),
    TEL("TEL", "Thomson-East Coast Line", Color(0xFF91572E)),
}

data class Station(
    val id: String,
    val name: String,
    val lines: Set<MRTLine>,
) {
    val sortedLines: List<MRTLine>
        get() = lines.sortedBy { it.code }
}

data class TrackEdge(
    val from: String,
    val to: String,
    val line: MRTLine,
    val minutes: Int,
)

data class RouteResult(
    val stations: List<Station>,
    val steps: List<RouteStep>,
    val estimatedMinutes: Int,
    val transferCount: Int,
    /** Minutes from the start until the train reaches each station, one per entry in [stations]. */
    val arrivals: List<Int>,
    /** Minutes from the start until the ride leaves each station: later than [arrivals] where you change trains. */
    val departures: List<Int>,
)

data class RouteStep(
    val line: MRTLine,
    val stations: List<Station>,
    val minutes: Int,
)

data class TrainServiceAlert(
    val status: Int?,
    val line: String?,
    val direction: String?,
    val stations: String?,
    val message: AlertMessage?,
) {
    val id: String = "${line ?: "ALL"}-${message?.createdDate ?: message?.content ?: "service"}"
}

data class AlertMessage(
    val content: String?,
    val createdDate: String?,
)

data class CrowdDensity(
    val station: String,
    val startTime: String?,
    val endTime: String?,
    val crowdLevel: String,
) {
    val id: String = "$station-${startTime.orEmpty()}"

    val displayLevel: String
        get() = when (crowdLevel.lowercase()) {
            "l" -> "Low"
            "m" -> "Moderate"
            "h" -> "High"
            else -> "Unavailable"
        }
}
