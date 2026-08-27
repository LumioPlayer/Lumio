package org.lumio.data.repository.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.lumio.core.logging.LumioLog
import org.lumio.data.repository.MediaRepository

private const val TAG = "MediaScanWorker"

@HiltWorker
class MediaScanWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val mediaRepository: MediaRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        LumioLog.i(TAG, "Executing periodic background media scan...")
        return try {
            mediaRepository.rescanMedia()
            Result.success()
        } catch (e: Exception) {
            LumioLog.e(TAG, "Background media scan worker failed: ${e.message}", e)
            Result.retry()
        }
    }
}
