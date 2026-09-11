package org.lumio.media.playback.media3.extractor

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekMap.SeekPoints
import androidx.media3.extractor.SeekPoint
import java.util.Arrays

/**
 * A resilient [SeekMap] for Matroska (.mkv) files that guarantees [isSeekable] is always true.
 *
 * This prevents ExoPlayer's ProgressiveMediaPeriod from coercing seek requests to 0
 * when the MKV container lacks a Cues index or has tracks/cues located after clusters.
 *
 * When cluster indices are available, it returns exact cluster boundaries.
 * Otherwise, it provides estimated cluster offsets while background indexing completes.
 */
@OptIn(UnstableApi::class)
class ClusterIndexSeekMap(
    @Volatile private var durationUs: Long,
    private val fileLength: Long = C.TIME_UNSET,
    private val firstClusterPosition: Long = 0L,
    timesUs: LongArray = LongArray(0),
    positions: LongArray = LongArray(0),
) : SeekMap {

    @Volatile
    private var clusterTimesUs: LongArray = timesUs

    @Volatile
    private var clusterPositions: LongArray = positions

    fun updateIndex(times: LongArray, positions: LongArray, durUs: Long = C.TIME_UNSET) {
        if (times.isNotEmpty() && positions.isNotEmpty() && times.size == positions.size) {
            clusterTimesUs = times
            clusterPositions = positions
        }
        if (durUs > 0L && durUs != C.TIME_UNSET) {
            durationUs = durUs
        }
    }

    override fun isSeekable(): Boolean = true

    override fun getDurationUs(): Long = if (durationUs > 0L) durationUs else C.TIME_UNSET

    override fun getSeekPoints(timeUs: Long): SeekPoints {
        val dur = if (durationUs > 0L) durationUs else Long.MAX_VALUE
        val targetTime = timeUs.coerceIn(0L, dur)

        val times = clusterTimesUs
        val pos = clusterPositions

        // Case 1: Indexed clusters available - frame-accurate binary search
        if (times.isNotEmpty() && pos.isNotEmpty()) {
            val floorIndex = binarySearchFloor(times, targetTime)
            val seekPoint = SeekPoint(times[floorIndex], pos[floorIndex])
            return if (seekPoint.timeUs == targetTime || floorIndex == times.lastIndex) {
                SeekPoints(seekPoint)
            } else {
                val nextSeekPoint = SeekPoint(times[floorIndex + 1], pos[floorIndex + 1])
                SeekPoints(seekPoint, nextSeekPoint)
            }
        }

        // Case 2: Linear cluster estimation based on file length
        if (durationUs > 0L && fileLength > 0L && fileLength != C.TIME_UNSET) {
            val usableLength = (fileLength - firstClusterPosition).coerceAtLeast(0L)
            val ratio = (targetTime.toDouble() / durationUs.toDouble()).coerceIn(0.0, 1.0)
            val estimatedOffset = firstClusterPosition + (ratio * usableLength).toLong()
            val clampedOffset = estimatedOffset.coerceIn(firstClusterPosition, (fileLength - 1L).coerceAtLeast(firstClusterPosition))
            return SeekPoints(SeekPoint(targetTime, clampedOffset))
        }

        // Case 3: Zero-length or unknown file fallback
        return SeekPoints(SeekPoint(targetTime, firstClusterPosition))
    }

    private fun binarySearchFloor(array: LongArray, value: Long): Int {
        var index = Arrays.binarySearch(array, value)
        if (index < 0) {
            index = -(index + 1) - 1
        }
        return index.coerceIn(0, array.size - 1)
    }

    override fun toString(): String {
        return "ClusterIndexSeekMap(durationUs=$durationUs, clustersCount=${clusterTimesUs.size}, isSeekable=true)"
    }
}
