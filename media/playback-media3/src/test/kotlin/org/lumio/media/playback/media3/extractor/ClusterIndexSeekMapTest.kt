package org.lumio.media.playback.media3.extractor

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.google.common.truth.Truth.assertThat
import org.junit.Test

@OptIn(UnstableApi::class)
class ClusterIndexSeekMapTest {

    @Test
    fun isSeekable_isAlwaysTrue() {
        val emptyMap = ClusterIndexSeekMap(durationUs = 10_000_000L)
        assertThat(emptyMap.isSeekable).isTrue()

        val populatedMap = ClusterIndexSeekMap(
            durationUs = 10_000_000L,
            timesUs = longArrayOf(0L, 2_000_000L, 5_000_000L),
            positions = longArrayOf(100L, 5_000L, 12_000L),
        )
        assertThat(populatedMap.isSeekable).isTrue()
    }

    @Test
    fun getSeekPoints_withIndexedClusters_returnsExactFloorCluster() {
        val times = longArrayOf(0L, 2_000_000L, 5_000_000L, 8_000_000L)
        val positions = longArrayOf(1000L, 5000L, 12000L, 20000L)
        val map = ClusterIndexSeekMap(
            durationUs = 10_000_000L,
            timesUs = times,
            positions = positions,
        )

        // Seeking to exactly 5.0 seconds
        val pointsExact = map.getSeekPoints(5_000_000L)
        assertThat(pointsExact.first.position).isEqualTo(12000L)
        assertThat(pointsExact.first.timeUs).isEqualTo(5_000_000L)

        // Seeking to 6.5 seconds (between 5s and 8s) -> floor is 5s, second is 8s
        val pointsBetween = map.getSeekPoints(6_500_000L)
        assertThat(pointsBetween.first.position).isEqualTo(12000L)
        assertThat(pointsBetween.first.timeUs).isEqualTo(5_000_000L)
        assertThat(pointsBetween.second.position).isEqualTo(20000L)
        assertThat(pointsBetween.second.timeUs).isEqualTo(8_000_000L)

        // Seeking before first cluster -> snaps to first
        val pointsBefore = map.getSeekPoints(500_000L)
        assertThat(pointsBefore.first.position).isEqualTo(1000L)
        assertThat(pointsBefore.first.timeUs).isEqualTo(0L)
    }

    @Test
    fun getSeekPoints_fallbackWithoutIndex_neverReturnsZeroForNonZeroTime() {
        val map = ClusterIndexSeekMap(
            durationUs = 100_000_000L, // 100s
            fileLength = 50_000_000L,  // 50MB
            firstClusterPosition = 10_000L,
        )

        // Seeking to 50% (50s)
        val points = map.getSeekPoints(50_000_000L)
        assertThat(points.first.timeUs).isEqualTo(50_000_000L)
        // Offset should be roughly ~50% between 10_000 and 50_000_000
        assertThat(points.first.position).isGreaterThan(20_000_000L)
        assertThat(points.first.position).isLessThan(30_000_000L)
    }

    @Test
    fun updateIndex_replacesEmptyWithAccurateSeekPoints() {
        val map = ClusterIndexSeekMap(
            durationUs = 20_000_000L,
            fileLength = 10_000_000L,
            firstClusterPosition = 1000L,
        )

        val newTimes = longArrayOf(0L, 5_000_000L, 10_000_000L)
        val newPositions = longArrayOf(1000L, 4000L, 8000L)
        map.updateIndex(newTimes, newPositions)

        val points = map.getSeekPoints(7_000_000L)
        assertThat(points.first.position).isEqualTo(4000L)
        assertThat(points.first.timeUs).isEqualTo(5_000_000L)
    }
}
