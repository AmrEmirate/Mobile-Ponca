package id.amr.poncafood.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.CheckInRequest
import id.amr.poncafood.data.api.CheckOutRequest
import id.amr.poncafood.data.local.room.AppDatabase

class SyncWorker(appContext: Context, workerParams: WorkerParameters) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val dao = database.offlineAbsenDao()
        val pendingAbsen = dao.getAllPendingAbsen()

        if (pendingAbsen.isEmpty()) {
            return Result.success()
        }

        val api = ApiClient.getClient(applicationContext)

        for (absen in pendingAbsen) {
            try {
                if (absen.isCheckIn) {
                    val req = CheckInRequest(absen.latitude, absen.longitude, absen.base64Photo, absen.targetUserId, absen.timestamp)
                    val response = api.checkIn("Bearer ${absen.token}", req)
                    if (response.isSuccessful) {
                        dao.deleteAbsen(absen)
                    }
                } else {
                    val req = CheckOutRequest(absen.latitude, absen.longitude, absen.base64Photo, absen.targetUserId, absen.timestamp)
                    val response = api.checkOut("Bearer ${absen.token}", req)
                    if (response.isSuccessful) {
                        dao.deleteAbsen(absen)
                    }
                }
            } catch (e: Exception) {
                return Result.retry()
            }
        }

        return Result.success()
    }
}
