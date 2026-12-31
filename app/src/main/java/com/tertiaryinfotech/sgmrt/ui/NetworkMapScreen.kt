package com.tertiaryinfotech.sgmrt.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.tertiaryinfotech.sgmrt.data.MRTNetwork
import com.tertiaryinfotech.sgmrt.data.stationCoordinates

private const val MAX_ZOOM = 14f

/** The whole network drawn from the app's own data: pinch to zoom in, and more station names appear. */
@Composable
fun NetworkMapScreen(network: MRTNetwork, modifier: Modifier = Modifier) {
    val open = rememberLinkOpener()
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenTitle("MRT map")
        Text("Pinch to zoom in and see every station.", color = Ember.Muted, style = MaterialTheme.typography.bodyMedium)
        NetworkMap(network, Modifier.weight(1f).fillMaxWidth())
        LineBadges(network.lineStations.keys.toList())
        TextButton(onClick = { open(LTA_RAIL_URL) }) { Text("Open LTA's official system map") }
    }
}

@Composable
private fun NetworkMap(network: MRTNetwork, modifier: Modifier) {
    var zoom by remember { mutableFloatStateOf(1f) }
    // How far the map's centre has moved, at the current zoom.
    var pan by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(Size.Zero) }

    fun zoomBy(factor: Float, around: Offset = size.center, drag: Offset = Offset.Zero) {
        val next = (zoom * factor).coerceIn(1f, MAX_ZOOM)
        val anchor = around - size.center
        val moved = (pan - anchor) * (next / zoom) + anchor + drag
        val limitX = size.width / 2 * (next - 1)
        val limitY = size.height / 2 * (next - 1)
        pan = Offset(moved.x.coerceIn(-limitX, limitX), moved.y.coerceIn(-limitY, limitY))
        zoom = next
    }

    val inset = with(LocalDensity.current) { 28.dp.toPx() }
    fun projection() = Projection(stationCoordinates.values, size, inset, inset, minWidth = 1.0, minHeight = 1.0)

    fun zoomIn() {
        // From the overview, go to the city: the middle of the map is a nature reserve.
        if (zoom == 1f) pan = size.center - projection().place(stationCoordinates.getValue("dhoby-ghaut"))
        zoomBy(1.8f)
    }

    val measurer = rememberTextMeasurer(cacheSize = 200)
    // Stations with the most lines get their names first.
    val stations = remember(network) { network.stations.sortedByDescending { it.lines.size } }

    Box(modifier.clip(RoundedCornerShape(18.dp)).background(Ember.Card)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { clip = true }
                .semantics { contentDescription = "Map of the MRT network" }
                .onSizeChanged { size = it.toSize() }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, drag, factor, _ -> zoomBy(factor, centroid, drag) }
                },
        ) {
            if (size == Size.Zero) return@Canvas
            val projection = projection()
            val places = stationCoordinates.mapValues { (_, point) -> center + (projection.place(point) - center) * zoom + pan }

            network.tracks.forEach { (line, ids) ->
                drawTrack(polyline(ids.map(places::getValue)), line.tint, (if (zoom < 3) 3 else 5).dp.toPx())
            }
            val view = this.size.toRect()
            val visible = stations.filter { view.contains(places.getValue(it.id)) }
            visible.asReversed().forEach { station ->
                val radius = when {
                    station.lines.size > 1 -> if (zoom < 3) 3.5f else 6f
                    zoom < 3 -> 1.5f
                    else -> 4f
                }
                drawStop(places.getValue(station.id), radius.dp.toPx(), ring = (if (zoom < 3) 1f else 2f).dp.toPx())
            }
            val style = TextStyle(color = Ember.Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            // Names stay clear of the stops and of the track between them.
            val track = network.tracks.flatMap { (_, ids) ->
                ids.map(places::getValue).zipWithNext().flatMap { (a, b) -> listOf(a, lerp(a, b, 0.25f), lerp(a, b, 0.5f), lerp(a, b, 0.75f), b) }
            }.filter(view::contains)
            val placer = LabelPlacer(this, avoid = track, strict = true)
            visible.forEach { station ->
                placer.draw(measurer.measure(station.name, style), places.getValue(station.id), gap = 8.dp.toPx())
            }
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ZoomButton(Icons.Filled.Add, "Zoom in", ::zoomIn)
            ZoomButton(Icons.Filled.Remove, "Zoom out") { zoomBy(1 / 1.8f) }
        }
    }
}

@Composable
private fun ZoomButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Ember.Selected, contentColor = Ember.Accent),
    ) { Icon(icon, contentDescription = label) }
}
