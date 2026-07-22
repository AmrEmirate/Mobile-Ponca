package id.amr.poncafood.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "offline_absensi")
data class OfflineAbsensi(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "CHECK_IN" or "CHECK_OUT"
    val lat: Double,
    val lng: Double,
    val base64Photo: String,
    val token: String,
    val targetUserId: Int? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "PENDING" // "PENDING", "FAILED"
)
