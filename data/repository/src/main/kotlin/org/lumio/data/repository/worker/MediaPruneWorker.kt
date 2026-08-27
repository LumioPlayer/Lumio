package org.lumio.data.repository.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.lumio.core.logging.LumioLog
import org.lumio.data.database.dao.HistoryDao
import org.lumio.data.thumbnail.ThumbnailCache

private const val TAG = "MediaPruneWorker"

@HiltWorker
class MediaPruneWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val historyDao: HistoryDao,
    private val thumbnailCache: ThumbnailCache,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        LumioLog.i(TAG, "Starting background maintenance prune...")
        return try {
            historyDao.pruneHistory(keepCount = 500)
            Result.success()
        } catch (e: Exception) {
            LumioLog.e(TAG, "Background prune worker failed: ${e.message}", e)
            Result.retry()
        }
    }
}
