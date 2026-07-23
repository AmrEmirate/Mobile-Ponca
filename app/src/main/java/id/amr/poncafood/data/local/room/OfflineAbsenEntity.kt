package id.amr.poncafood.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "offline_absen")
data class OfflineAbsenEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val isCheckIn: Boolean,
    val latitude: Double,
    val longitude: Double,
    val base64Photo: String,
    val targetUserId: Int?,
    val token: String,
    val timestamp: Long = System.currentTimeMillis()
)
