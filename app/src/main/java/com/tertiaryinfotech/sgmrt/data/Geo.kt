package com.tertiaryinfotech.sgmrt.data

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

/** Metres east and north. */
data class Offset2D(val x: Double, val y: Double)

private const val METRES_PER_DEGREE = 111_195.0

/** Metres east and north to another place. Flat-earth maths: Singapore is small enough for it to be exact to a metre or so. */
fun GeoPoint.offsetTo(other: GeoPoint) = Offset2D(
    x = (other.longitude - longitude) * METRES_PER_DEGREE * cos(latitude * PI / 180),
    y = (other.latitude - latitude) * METRES_PER_DEGREE,
)

fun GeoPoint.distanceTo(other: GeoPoint): Double = offsetTo(other).let { hypot(it.x, it.y) }
