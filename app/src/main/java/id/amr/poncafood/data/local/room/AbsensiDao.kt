package id.amr.poncafood.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete

@Dao
interface AbsensiDao {
    @Insert
    suspend fun insert(absensi: OfflineAbsensi): Long

    @Query("SELECT * FROM offline_absensi WHERE status = 'PENDING' ORDER BY timestamp ASC")
    suspend fun getPendingAbsensi(): List<OfflineAbsensi>

    @Delete
    suspend fun delete(absensi: OfflineAbsensi)

    @Query("UPDATE offline_absensi SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Int, status: String)
}
