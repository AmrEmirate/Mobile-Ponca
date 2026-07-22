package id.amr.poncafood.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.CheckInRequest
import id.amr.poncafood.data.api.CheckOutRequest
import id.amr.poncafood.data.local.room.AppDatabase

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val dao = database.absensiDao()
        val pendingList = dao.getPendingAbsensi()

        if (pendingList.isEmpty()) {
            return Result.success()
        }

        val api = ApiClient.getClient(applicationContext)
        var hasFailures = false

        for (absen in pendingList) {
            try {
                val tokenStr = "Bearer ${absen.token}"
                val response = if (absen.type == "CHECK_IN") {
                    val req = CheckInRequest(absen.lat, absen.lng, absen.base64Photo, absen.targetUserId)
                    api.checkIn(tokenStr, req)
                } else {
                    val req = CheckOutRequest(absen.lat, absen.lng, absen.base64Photo, absen.targetUserId)
                    api.checkOut(tokenStr, req)
                }

                if (response.isSuccessful) {
                    dao.delete(absen)
                } else {
                    // if it's 403 or 400 (Face not match, already checked in, etc), we might want to just delete it or mark as failed
                    // Because retrying won't change the validation result
                    val code = response.code()
                    if (code in 400..499) {
                        dao.updateStatus(absen.id, "FAILED_VALIDATION")
                    } else {
                        hasFailures = true
                    }
                }
            } catch (e: Exception) {
                Log.e("SyncWorker", "Error syncing absensi id ${absen.id}", e)
                hasFailures = true
            }
        }

        return if (hasFailures) Result.retry() else Result.success()
    }
}
