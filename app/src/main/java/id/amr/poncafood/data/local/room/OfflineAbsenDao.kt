package id.amr.poncafood.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete

@Dao
@JvmSuppressWildcards
interface OfflineAbsenDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAbsen(absen: OfflineAbsenEntity): Long

    @Query("SELECT * FROM offline_absen ORDER BY timestamp ASC")
    suspend fun getAllPendingAbsen(): List<OfflineAbsenEntity>

    @Delete
    suspend fun deleteAbsen(absen: OfflineAbsenEntity): Int
}
