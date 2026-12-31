package com.tertiaryinfotech.sgmrt.ride

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.tertiaryinfotech.sgmrt.MainActivity
import com.tertiaryinfotech.sgmrt.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps [Ride] going while the phone is locked, with a notification that shows the next stop and has the
 * button to stop the alarm. It starts with "Start journey" and stops itself when the ride ends.
 */
class RideService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var startId = 0
    private var shown: String? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(RIDE_CHANNEL, "Journey in progress", NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(ARRIVAL_CHANNEL, "Arrival alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                    // AlarmSound rings and vibrates.
                    setSound(null, null)
                    enableVibration(false)
                },
            )
        )
        scope.launch {
            Ride.journey.collectLatest { journey ->
                if (journey == null) {
                    stopSelf(startId)
                } else {
                    while (true) {
                        show(journey)
                        delay(1_000)
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        this.startId = startId
        val journey = Ride.journey.value
        if (intent?.action == ACTION_END || journey == null) {
            Ride.end()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        shown = null
        // Twice the ride, plus half an hour.
        keepAwake(minutes = journey.route.estimatedMinutes * 2L + 30)
        show(journey)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    /** In a tunnel no GPS fix wakes the phone, and the clock still has to reach the arrival time. */
    private fun keepAwake(minutes: Long) {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LahLahMRT:ride")
            .apply { acquire(minutes * 60_000) }
    }

    private fun show(journey: JourneyTracker) {
        val text = headline(journey, Ride.now())
        if (text.title == shown) return
        shown = text.title
        val arrived = journey.arrival != null
        // Only as long as the alarm rings.
        if (arrived) keepAwake(minutes = 4)
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val end = PendingIntent.getService(
            this, 0, Intent(this, RideService::class.java).setAction(ACTION_END), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(this, if (arrived) ARRIVAL_CHANNEL else RIDE_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(getColor(R.color.ember))
            .setContentTitle(text.title)
            .setContentText(if (arrived) text.detail else "On the way to ${journey.destination}")
            .setContentIntent(open)
            .setOngoing(true)
            .setCategory(if (arrived) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(if (arrived) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, if (arrived) "Stop alarm" else "End journey", end)
            .build()
        // A new id on arrival, so that it pops up instead of quietly replacing the old text.
        runCatching {
            ServiceCompat.startForeground(
                this, if (arrived) ARRIVAL_ID else RIDE_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        }
    }

    private companion object {
        const val ACTION_END = "com.tertiaryinfotech.sgmrt.END_RIDE"
        const val RIDE_CHANNEL = "ride"
        const val ARRIVAL_CHANNEL = "arrival"
        const val RIDE_ID = 1
        const val ARRIVAL_ID = 2
    }
}
