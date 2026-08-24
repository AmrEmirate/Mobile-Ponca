package id.amr.poncaabsensi.data.local

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import id.amr.poncaabsensi.MainActivity
import id.amr.poncaabsensi.R
import id.amr.poncaabsensi.utils.LatLngPoint
import id.amr.poncaabsensi.utils.SpatialMath
import kotlinx.coroutines.*
import java.time.Instant
import java.time.format.DateTimeFormatter

class CourierTrackingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var dbHelper: CourierDatabaseHelper
    private lateinit var syncManager: CourierSyncManager

    private var assignmentId: Int? = null
    private var routeName: String = "Rute Harian"
    private var currentTargetStore: String = "Toko Tujuan"
    private var polylinePoints: List<LatLngPoint> = emptyList()

    private var consecutiveDeviationCount = 0
    private val DEVIATION_THRESHOLD_METERS = 150.0
    private val DEVIATION_CONSECUTIVE_TRIGGER = 3

    companion object {
        const val ACTION_START = "ACTION_START_TRACKING"
        const val ACTION_STOP = "ACTION_STOP_TRACKING"
        const val ACTION_UPDATE_TARGET = "ACTION_UPDATE_TARGET"

        const val EXTRA_ASSIGNMENT_ID = "EXTRA_ASSIGNMENT_ID"
        const val EXTRA_ROUTE_NAME = "EXTRA_ROUTE_NAME"
        const val EXTRA_TARGET_STORE = "EXTRA_TARGET_STORE"
        const val EXTRA_POLYLINE_JSON = "EXTRA_POLYLINE_JSON"

        private const val CHANNEL_TRACKING_ID = "courier_tracking_channel"
        private const val CHANNEL_ALERT_ID = "courier_alert_channel"
        private const val NOTIFICATION_TRACKING_ID = 9001
        private const val NOTIFICATION_ALERT_ID = 9002

        fun startTracking(
            context: Context,
            assignmentId: Int,
            routeName: String,
            targetStore: String,
            polylineJson: String?
        ) {
            val intent = Intent(context, CourierTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ASSIGNMENT_ID, assignmentId)
                putExtra(EXTRA_ROUTE_NAME, routeName)
                putExtra(EXTRA_TARGET_STORE, targetStore)
                putExtra(EXTRA_POLYLINE_JSON, polylineJson)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopTracking(context: Context) {
            val intent = Intent(context, CourierTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun updateTargetStore(context: Context, targetStore: String) {
            val intent = Intent(context, CourierTrackingService::class.java).apply {
                action = ACTION_UPDATE_TARGET
                putExtra(EXTRA_TARGET_STORE, targetStore)
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        dbHelper = CourierDatabaseHelper(applicationContext)
        syncManager = CourierSyncManager(applicationContext)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                assignmentId = intent.getIntExtra(EXTRA_ASSIGNMENT_ID, -1).takeIf { it != -1 }
                routeName = intent.getStringExtra(EXTRA_ROUTE_NAME) ?: "Rute Pengantaran"
                currentTargetStore = intent.getStringExtra(EXTRA_TARGET_STORE) ?: "Toko Pertama"
                val polyJson = intent.getStringExtra(EXTRA_POLYLINE_JSON)
                polylinePoints = SpatialMath.parsePolylineJson(polyJson)

                startForegroundWithNotification()
                startLocationUpdates()
            }
            ACTION_UPDATE_TARGET -> {
                val newTarget = intent.getStringExtra(EXTRA_TARGET_STORE)
                if (!newTarget.isNullOrBlank()) {
                    currentTargetStore = newTarget
                    updateForegroundNotification()
                }
            }
            ACTION_STOP -> {
                stopLocationUpdates()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // 1. Channel Tracking (Low importance, sticky status bar)
            val trackingChannel = NotificationChannel(
                CHANNEL_TRACKING_ID,
                "Status Tracking Kurir Ponca",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifikasi status tracking aktif rute kurir"
                setShowBadge(false)
            }
            manager?.createNotificationChannel(trackingChannel)

            // 2. Channel Alert Deviasi (High importance, Heads-up + Vibrate + Sound)
            val alertChannel = NotificationChannel(
                CHANNEL_ALERT_ID,
                "Peringatan Deviasi Rute",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Peringatan saat kurir keluar dari rute standar"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
            }
            manager?.createNotificationChannel(alertChannel)
        }
    }

    private fun buildTrackingNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_TRACKING_ID)
            .setContentTitle("🛵 Tracking Rute Kurir: $routeName")
            .setContentText("Menuju: $currentTargetStore • GPS Aktif")
            .setSmallIcon(R.mipmap.ic_launcher_ponca)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun startForegroundWithNotification() {
        val notification = buildTrackingNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_TRACKING_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_TRACKING_ID, notification)
        }
    }

    private fun updateForegroundNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_TRACKING_ID, buildTrackingNotification())
    }

    private fun triggerDeviationAlert(deviationMeters: Double) {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 1, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alertNotification = NotificationCompat.Builder(this, CHANNEL_ALERT_ID)
            .setContentTitle("⚠️ Keluar Jalur Rute!")
            .setContentText("Anda melenceng ${deviationMeters.toInt()}m dari rute standar. Harap kembali ke jalur.")
            .setSmallIcon(R.mipmap.ic_launcher_ponca)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 400, 200, 400))
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ALERT_ID, alertNotification)

        // Getar tambahan hardware
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 300, 150, 300), -1)
            }
        } catch (e: Exception) {
            // Ignore vibration error
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            30000L // 30 detik
        ).apply {
            setMinUpdateIntervalMillis(15000L) // minimal 15 detik
            setMinUpdateDistanceMeters(15f)     // minimal 15 meter
        }.build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    processLocationUpdate(location)
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Log.e("CourierTrackingService", "Location permission missing: ${e.message}")
        }
    }

    private fun processLocationUpdate(location: Location) {
        val lat = location.latitude
        val lng = location.longitude
        val speed = if (location.hasSpeed()) location.speed else null
        val recordedAt = DateTimeFormatter.ISO_INSTANT.format(Instant.now())

        serviceScope.launch {
            // 1. Simpan ke local SQLite buffer
            dbHelper.insertLocation(assignmentId, lat, lng, speed, recordedAt)

            // 2. Hitung deviasi cross-track terhadap rute standar jika polyline tersedia
            if (polylinePoints.isNotEmpty()) {
                val currentPoint = LatLngPoint(lat, lng)
                val distanceToRoute = SpatialMath.calculateMinDistanceToPolylineMeters(currentPoint, polylinePoints)

                if (distanceToRoute > DEVIATION_THRESHOLD_METERS) {
                    consecutiveDeviationCount++
                    if (consecutiveDeviationCount >= DEVIATION_CONSECUTIVE_TRIGGER) {
                        Log.w("CourierTrackingService", "Route Deviation detected: ${distanceToRoute}m (3x consecutive)")
                        triggerDeviationAlert(distanceToRoute)
                        dbHelper.insertDeviation(assignmentId, lat, lng, distanceToRoute, recordedAt)
                        // Reset counter agar tidak membombardir notifikasi setiap detik
                        consecutiveDeviationCount = 0
                    }
                } else {
                    consecutiveDeviationCount = 0
                }
            }

            // 3. Auto-sync batch ke server jika online
            syncManager.syncPendingBuffer()
        }
    }

    private fun stopLocationUpdates() {
        if (::fusedLocationClient.isInitialized && ::locationCallback.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        serviceScope.cancel()
    }

    override fun onDestroy() {
        stopLocationUpdates()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
