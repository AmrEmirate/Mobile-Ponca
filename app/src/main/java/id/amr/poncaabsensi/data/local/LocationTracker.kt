package id.amr.poncaabsensi.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await

class LocationTracker(context: Context) {
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location? {
        return try {
            val priority = com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY
            val location = fusedLocationClient.getCurrentLocation(priority, null).await()
            if (location != null) {
                val isMockApiS = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && location.isMock
                val isMockLegacy = @Suppress("DEPRECATION") location.isFromMockProvider
                val isMockExtras = location.extras?.getBoolean("mockLocation") == true
                if (isMockApiS || isMockLegacy || isMockExtras) {
                    throw SecurityException("MOCK_LOCATION")
                }
            }
            location
        } catch (e: SecurityException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}
