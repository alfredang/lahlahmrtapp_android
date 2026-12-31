package com.tertiaryinfotech.sgmrt.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tertiaryinfotech.sgmrt.data.MRTNetwork
import com.tertiaryinfotech.sgmrt.data.stationCoordinates
import com.tertiaryinfotech.sgmrt.model.RouteResult
import com.tertiaryinfotech.sgmrt.ride.JourneyTracker
import com.tertiaryinfotech.sgmrt.ride.Ride
import kotlin.math.PI
import kotlin.math.atan2

/**
 * The route drawn on the network, true to geography, with a train riding along it.
 *
 * Before a ride the train runs the whole route in a loop as a preview. During a ride it sits where the rider is.
 */
@Composable
fun RouteMap(network: MRTNetwork, route: RouteResult, journey: JourneyTracker?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val still = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    var elapsed by remember(route) { mutableLongStateOf(0L) }
    val moving = if (journey == null) !still else journey.arrival == null
    LaunchedEffect(route, moving) {
        if (!moving) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) withFrameMillis { elapsed = it - start }
    }

    val measurer = rememberTextMeasurer(cacheSize = 64)
    val description = if (journey == null) {
        "Map of the route from ${route.stations.first().name} to ${route.stations.last().name}"
    } else {
        "Your train on the way to ${journey.destination}"
    }

    Canvas(modifier.semantics { contentDescription = description }) {
        val now = elapsed // Read here, so that each frame only draws again.
        val minutes = when {
            journey != null -> journey.progress(Ride.now())
            still -> 0.0
            else -> {
                // About half a second a stop, then a short rest at the destination.
                val ride = (route.stations.size * 0.55).coerceIn(4.0, 14.0)
                minOf(1.0, (now / 1000.0) % (ride + 1.5) / ride) * route.estimatedMinutes
            }
        }
        val pulse = if (still) 0f else (now % 1_600) / 1_600f

        val coordinates = route.stations.map { stationCoordinates.getValue(it.id) }
        // Two neighbouring stations should not be blown up to fill the card.
        val projection = Projection(coordinates, size, 44.dp.toPx(), 40.dp.toPx(), minWidth = 1_500.0, minHeight = 1_000.0)
        val points = coordinates.map(projection::place)

        network.tracks.forEach { (line, ids) ->
            val path = polyline(ids.map { projection.place(stationCoordinates.getValue(it)) })
            drawTrack(path, line.tint.copy(alpha = 0.16f), 3.dp.toPx())
        }

        // The route in its line colours: pale ahead of the train, solid behind it.
        val (at, t) = route.segmentAt(minutes)
        val changes = mutableListOf<Int>()
        var index = 0
        route.steps.forEach { step ->
            val end = index + step.stations.lastIndex
            val whole = polyline(points.subList(index, end + 1))
            drawTrack(whole, Color.White, 11.dp.toPx())
            drawTrack(whole, step.line.tint.copy(alpha = 0.35f), 6.dp.toPx())
            if (at >= index) {
                val done = points.subList(index, minOf(end, at) + 1).toMutableList()
                if (at < end) done += lerp(points[at], points[at + 1], t)
                drawTrack(polyline(done), step.line.tint, 6.dp.toPx())
            }
            index = end
            if (end < points.lastIndex) changes += end
        }

        points.forEachIndexed { i, point ->
            val major = i == 0 || i == points.lastIndex || i in changes
            drawStop(point, radius = (if (major) 6 else 3).dp.toPx(), ring = (if (major) 3f else 1.5f).dp.toPx())
        }
        drawCircle(Ember.Fill.copy(alpha = 1 - pulse), (8 + 12 * pulse).dp.toPx(), points.last(), style = Stroke(2.5.dp.toPx()))

        drawTrain(points, at, t)

        val next = if (journey == null) -1 else route.arrivals.indexOfFirst { it > minutes }
        val labelled = (listOf(points.lastIndex, 0) + changes + next).filter { it >= 0 }.distinct()
        val placer = LabelPlacer(this, avoid = points)
        labelled.forEach { i ->
            val isEnd = i == 0 || i == points.lastIndex
            val style = TextStyle(
                color = Ember.Ink,
                fontSize = if (isEnd) 14.sp else 12.sp,
                fontWeight = if (isEnd) FontWeight.Bold else FontWeight.SemiBold,
            )
            placer.draw(measurer.measure(route.stations[i].name, style), points[i], gap = 14.dp.toPx())
        }
    }
}

/** The stretch of track the train is on, and how far along it. */
private fun RouteResult.segmentAt(minutes: Double): Pair<Int, Float> {
    if (minutes <= 0) return 0 to 0f
    val next = arrivals.indexOfFirst { it > minutes }
    if (next <= 0) return stations.lastIndex to 0f
    val from = departures[next - 1]
    return next - 1 to maxOf(0.0, (minutes - from) / (arrivals[next] - from)).toFloat()
}

/** Three cars that follow the bends of the track. */
private fun DrawScope.drawTrain(points: List<Offset>, index: Int, t: Float) {
    val lengths = points.zipWithNext().runningFold(0f) { sum, (a, b) -> sum + (b - a).getDistance() }
    val head = if (index >= points.lastIndex) lengths.last() else lengths[index] + (lengths[index + 1] - lengths[index]) * t

    val car = Size(17.dp.toPx(), 13.dp.toPx())
    val ribbon = 3.5.dp.toPx()
    for (k in 2 downTo 0) {
        val length = head - k * (car.width + 2.5.dp.toPx())
        val i = (lengths.indexOfFirst { it > length }.let { if (it < 0) points.lastIndex else it } - 1).coerceIn(0, points.lastIndex - 1)
        val a = points[i]
        val b = points[i + 1]
        val span = lengths[i + 1] - lengths[i]
        // Before the start the cars queue up in line with the first stretch of track.
        val spot = lerp(a, b, if (span == 0f) 0f else minOf(1f, (length - lengths[i]) / span))
        val degrees = (atan2(b.y - a.y, b.x - a.x) * 180 / PI).toFloat()
        val corner = CornerRadius((if (k == 0) 5 else 3).dp.toPx())
        val topLeft = Offset(-car.width / 2, -car.height / 2)
        withTransform({
            translate(spot.x, spot.y)
            rotate(degrees, Offset.Zero)
        }) {
            drawRoundRect(Color.White, topLeft, car, corner, style = Stroke(4.dp.toPx()))
            drawRoundRect(Ember.Ink, topLeft, car, corner)
            drawRect(
                Ember.Fill,
                Offset(topLeft.x + 2.dp.toPx(), -ribbon / 2),
                Size(car.width - (if (k == 0) 8 else 4).dp.toPx(), ribbon),
            )
            if (k == 0) {
                drawRoundRect(
                    Color.White, Offset(car.width / 2 - 5.dp.toPx(), -4.dp.toPx()),
                    Size(3.dp.toPx(), 8.dp.toPx()), CornerRadius(1.5.dp.toPx()),
                )
            }
        }
    }
}
