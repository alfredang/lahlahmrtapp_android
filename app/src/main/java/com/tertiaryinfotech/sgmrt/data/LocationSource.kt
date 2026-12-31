package com.tertiaryinfotech.sgmrt.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat

val LOCATION_PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

fun Context.canUseLocation(): Boolean =
    LOCATION_PERMISSIONS.any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

val Location.point get() = GeoPoint(latitude, longitude)

/** Positions from the phone itself, so it also works without Google Play services. */
class LocationSource(private val context: Context, private val onFix: (Location) -> Unit) {
    private val manager = context.getSystemService(LocationManager::class.java)
    private var running = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = onFix(location)

        // Android 10 and older call these, and crash when they are missing.
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit

        @Deprecated("Only called by Android 9 and older")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    /** Starts updates, with the last known position first. Does nothing without permission. */
    @SuppressLint("MissingPermission")
    fun start(intervalMillis: Long) {
        if (running || !context.canUseLocation()) return
        running = true
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).filter { it in manager.allProviders }
        providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.elapsedRealtimeNanos }
            ?.let(onFix)
        // GPS refuses an approximate-only permission on Android 11 and older.
        providers.forEach { runCatching { manager.requestLocationUpdates(it, intervalMillis, 0f, listener, Looper.getMainLooper()) } }
    }

    fun stop() {
        running = false
        manager.removeUpdates(listener)
    }
}
