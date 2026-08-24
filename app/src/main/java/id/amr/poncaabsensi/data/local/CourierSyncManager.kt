package id.amr.poncaabsensi.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import id.amr.poncaabsensi.data.api.ApiClient
import id.amr.poncaabsensi.data.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CourierSyncManager(private val context: Context) {

    private val dbHelper = CourierDatabaseHelper(context)
    private val securityManager = SecurityManager(context)
    private val apiService = ApiClient.getClient(context)

    fun isOnline(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Memicu sinkronisasi antrean data offline ke server jika ada koneksi internet aktif.
     */
    suspend fun syncPendingBuffer(): Boolean = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            Log.d("CourierSyncManager", "Device is offline. Skipping sync.")
            return@withContext false
        }

        val token = securityManager.getToken()
        if (token.isNullOrEmpty()) {
            Log.d("CourierSyncManager", "No token available. Skipping sync.")
            return@withContext false
        }

        val authHeader = "Bearer $token"
        var anySynced = false

        try {
            // 1. Sync Locations
            val unsyncedLocations = dbHelper.getUnsyncedLocations(limit = 100)
            if (unsyncedLocations.isNotEmpty()) {
                val assignmentId = unsyncedLocations.first().assignmentId
                val items = unsyncedLocations.map {
                    LocationBatchItem(
                        latitude = it.latitude,
                        longitude = it.longitude,
                        speed = it.speed,
                        recordedAt = it.recordedAt
                    )
                }

                val response = apiService.batchCourierLocations(
                    token = authHeader,
                    request = LocationBatchRequest(
                        assignmentId = assignmentId,
                        locations = items
                    )
                )

                if (response.isSuccessful) {
                    val ids = unsyncedLocations.map { it.id }
                    dbHelper.markLocationsSynced(ids)
                    anySynced = true
                    Log.d("CourierSyncManager", "Synced ${ids.size} location points successfully.")
                }
            }

            // 2. Sync Deviations
            val unsyncedDeviations = dbHelper.getUnsyncedDeviations(limit = 50)
            if (unsyncedDeviations.isNotEmpty()) {
                val assignmentId = unsyncedDeviations.first().assignmentId
                val items = unsyncedDeviations.map {
                    DeviationBatchItem(
                        latitude = it.latitude,
                        longitude = it.longitude,
                        distanceDeviationMeters = it.distance,
                        recordedAt = it.recordedAt
                    )
                }

                val response = apiService.logCourierDeviations(
                    token = authHeader,
                    request = DeviationBatchRequest(
                        assignmentId = assignmentId,
                        deviations = items
                    )
                )

                if (response.isSuccessful) {
                    val ids = unsyncedDeviations.map { it.id }
                    dbHelper.markDeviationsSynced(ids)
                    anySynced = true
                    Log.d("CourierSyncManager", "Synced ${ids.size} deviation logs successfully.")
                }
            }

            // 3. Sync Store Visits
            val unsyncedVisits = dbHelper.getUnsyncedVisits()
            if (unsyncedVisits.isNotEmpty()) {
                val syncedIds = mutableListOf<Long>()
                for (visit in unsyncedVisits) {
                    val response = apiService.checkInCourierStop(
                        token = authHeader,
                        stopId = visit.routeStopId,
                        request = CheckInStopRequest(
                            assignmentId = visit.assignmentId,
                            notes = visit.notes,
                            checkinTime = visit.checkinTime
                        )
                    )
                    if (response.isSuccessful) {
                        syncedIds.add(visit.id)
                    }
                }
                if (syncedIds.isNotEmpty()) {
                    dbHelper.markVisitsSynced(syncedIds)
                    anySynced = true
                    Log.d("CourierSyncManager", "Synced ${syncedIds.size} store visits successfully.")
                }
            }

        } catch (e: Exception) {
            Log.e("CourierSyncManager", "Error syncing courier buffer: ${e.message}", e)
        }

        return@withContext anySynced
    }
}
