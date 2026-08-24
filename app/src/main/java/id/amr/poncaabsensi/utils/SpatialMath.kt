package id.amr.poncaabsensi.utils

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double
)

object SpatialMath {

    private const val EARTH_RADIUS_METERS = 6371000.0

    /**
     * Menghitung jarak Haversine antara dua koordinat dalam satuan meter.
     */
    fun calculateHaversineDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Menghitung jarak terpendek (meter) dari sebuah titik GPS P ke segmen garis A -> B.
     * Menggunakan proyeksi titik ke garis lurus (Cross-Track Distance).
     */
    fun distanceToSegmentMeters(
        p: LatLngPoint,
        a: LatLngPoint,
        b: LatLngPoint
    ): Double {
        // Konversi koordinat ke pendekatan Cartesian lokal dalam meter
        val midLat = (a.latitude + b.latitude + p.latitude) / 3.0
        val latToMeters = 111139.0
        val lonToMeters = 111139.0 * cos(Math.toRadians(midLat))

        val ax = a.longitude * lonToMeters
        val ay = a.latitude * latToMeters
        val bx = b.longitude * lonToMeters
        val by = b.latitude * latToMeters
        val px = p.longitude * lonToMeters
        val py = p.latitude * latToMeters

        val dx = bx - ax
        val dy = by - ay
        val lengthSq = dx * dx + dy * dy

        if (lengthSq == 0.0) {
            return calculateHaversineDistanceMeters(p.latitude, p.longitude, a.latitude, a.longitude)
        }

        // Hitung faktor proyeksi t [0, 1]
        val t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / lengthSq))
        val projX = ax + t * dx
        val projY = ay + t * dy

        val distX = px - projX
        val distY = py - projY
        return sqrt(distX * distX + distY * distY)
    }

    /**
     * Menghitung deviasi jarak terpendek dari posisi kurir saat ini terhadap seluruh garis polyline rute standar.
     * Jika polyline kosong / hanya 1 titik, fallback ke jarak terhadap stop tujuan terdekat.
     */
    fun calculateMinDistanceToPolylineMeters(
        currentLocation: LatLngPoint,
        polyline: List<LatLngPoint>
    ): Double {
        if (polyline.isEmpty()) return 0.0
        if (polyline.size == 1) {
            return calculateHaversineDistanceMeters(
                currentLocation.latitude,
                currentLocation.longitude,
                polyline[0].latitude,
                polyline[0].longitude
            )
        }

        var minDistance = Double.MAX_VALUE
        for (i in 0 until polyline.size - 1) {
            val dist = distanceToSegmentMeters(currentLocation, polyline[i], polyline[i + 1])
            if (dist < minDistance) {
                minDistance = dist
            }
        }
        return minDistance
    }

    /**
     * Parse string polyline JSON (bisa berupa `[{"lat": x, "lng": y}, ...]` atau `[[lat, lng], ...]`)
     */
    fun parsePolylineJson(rawJson: String?): List<LatLngPoint> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val result = mutableListOf<LatLngPoint>()
        try {
            val array = JSONArray(rawJson.trim())
            for (i in 0 until array.length()) {
                val item = array.get(i)
                if (item is JSONObject) {
                    val lat = item.optDouble("lat", item.optDouble("latitude", Double.NaN))
                    val lng = item.optDouble("lng", item.optDouble("longitude", item.optDouble("lon", Double.NaN)))
                    if (!lat.isNaN() && !lng.isNaN()) {
                        result.add(LatLngPoint(lat, lng))
                    }
                } else if (item is JSONArray && item.length() >= 2) {
                    val lat = item.getDouble(0)
                    val lng = item.getDouble(1)
                    result.add(LatLngPoint(lat, lng))
                }
            }
        } catch (e: Exception) {
            // Ignore error format parse
        }
        return result
    }
}
