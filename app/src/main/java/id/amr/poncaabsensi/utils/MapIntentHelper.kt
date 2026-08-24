package id.amr.poncaabsensi.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object MapIntentHelper {

    /**
     * Membuka petunjuk arah belokan demi belokan (Turn-by-turn navigation) di aplikasi Google Maps.
     * Fallback ke browser jika aplikasi Google Maps tidak terinstal.
     */
    fun openGoogleMapsNavigation(
        context: Context,
        destinationLat: Double,
        destinationLng: Double,
        storeName: String? = null
    ) {
        try {
            // Intent khusus navigasi Google Maps
            val uri = Uri.parse("google.navigation:q=$destinationLat,$destinationLng&mode=d")
            val mapIntent = Intent(Intent.ACTION_VIEW, uri)
            mapIntent.setPackage("com.google.android.apps.maps")
            mapIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

            if (mapIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapIntent)
            } else {
                // Fallback 1: geo intent umum
                val geoUri = Uri.parse("geo:$destinationLat,$destinationLng?q=$destinationLat,$destinationLng(${Uri.encode(storeName ?: "Tujuan")})")
                val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
                geoIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                if (geoIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(geoIntent)
                } else {
                    // Fallback 2: Google Maps Web
                    val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destinationLat,$destinationLng")
                    val webIntent = Intent(Intent.ACTION_VIEW, webUri)
                    webIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(webIntent)
                }
            }
        } catch (e: Exception) {
            try {
                val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destinationLat,$destinationLng")
                val webIntent = Intent(Intent.ACTION_VIEW, webUri)
                webIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(webIntent)
            } catch (ex: Exception) {
                Toast.makeText(context, "Tidak dapat membuka peta navigasi: ${ex.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
