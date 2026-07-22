package id.amr.poncafood.data.local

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
            
            if (location != null && location.isFromMockProvider) {
                throw SecurityException("Terdeteksi menggunakan Fake GPS!")
            }
            
            location
        } catch (e: SecurityException) {
            throw e // Re-throw to be handled by caller
        } catch (e: Exception) {
            null
        }
    }
}
