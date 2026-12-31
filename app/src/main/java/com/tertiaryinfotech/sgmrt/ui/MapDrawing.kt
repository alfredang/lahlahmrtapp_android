package com.tertiaryinfotech.sgmrt.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.sgmrt.data.GeoPoint
import com.tertiaryinfotech.sgmrt.data.offsetTo

/** Places coordinates on the canvas: [fitting] fills it, north is up. */
class Projection(fitting: Collection<GeoPoint>, size: Size, insetX: Float, insetY: Float, minWidth: Double, minHeight: Double) {
    private val origin = fitting.first()
    private val scale: Double
    private val shiftX: Double
    private val shiftY: Double

    init {
        val offsets = fitting.map { origin.offsetTo(it) }
        val minX = offsets.minOf { it.x }
        val maxX = offsets.maxOf { it.x }
        val minY = offsets.minOf { it.y }
        val maxY = offsets.maxOf { it.y }
        scale = minOf(
            (size.width - insetX * 2) / maxOf(minWidth, maxX - minX),
            (size.height - insetY * 2) / maxOf(minHeight, maxY - minY),
        )
        shiftX = size.width / 2 - (minX + maxX) / 2 * scale
        shiftY = size.height / 2 + (minY + maxY) / 2 * scale
    }

    fun place(point: GeoPoint): Offset =
        origin.offsetTo(point).let { Offset((shiftX + it.x * scale).toFloat(), (shiftY - it.y * scale).toFloat()) }
}

fun polyline(points: List<Offset>): Path = Path().apply {
    points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
}

fun DrawScope.drawTrack(path: Path, color: Color, width: Float) =
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

fun DrawScope.drawStop(centre: Offset, radius: Float, ring: Float) {
    drawCircle(Color.White, radius, centre)
    drawCircle(Ember.Ink, radius, centre, style = Stroke(ring))
}

/**
 * Writes station names beside their stops, most important first. A name that would cover another one is left out,
 * and with [strict] also one that would cover any of the [avoid] points.
 */
class LabelPlacer(private val scope: DrawScope, private val avoid: List<Offset>, private val strict: Boolean = false) {
    private val taken = mutableListOf<Rect>()

    fun draw(text: TextLayoutResult, at: Offset, gap: Float): Unit = with(scope) {
        val width = text.size.width.toFloat()
        val height = text.size.height.toFloat()
        val edge = 6.dp.toPx()
        val left = (at.x - width / 2).coerceIn(edge, maxOf(edge, size.width - width - edge))
        val padX = 4.dp.toPx()
        val padY = 1.dp.toPx()
        val free = listOf(
            Offset(left, at.y - height - gap),
            Offset(left, at.y + gap),
            Offset(at.x + gap, at.y - height / 2),
            Offset(at.x - width - gap, at.y - height / 2),
        ).map { Rect(it.x - padX, it.y - padY, it.x + width + padX, it.y + height + padY) }.filter { box ->
            box.left >= 0 && box.top >= 0 && box.right <= size.width && box.bottom <= size.height &&
                taken.none { it.overlaps(box) }
        }
        // Prefer a spot clear of the stops.
        val clear = free.firstOrNull { box -> avoid.none { box.inflate(if (strict) 0f else padX).contains(it) } }
        val box = clear ?: free.firstOrNull()?.takeUnless { strict } ?: return
        taken += box
        drawRoundRect(Color.White.copy(alpha = 0.85f), box.topLeft, box.size, CornerRadius(5.dp.toPx()))
        drawText(text, topLeft = Offset(box.left + padX, box.top + padY))
    }
}
