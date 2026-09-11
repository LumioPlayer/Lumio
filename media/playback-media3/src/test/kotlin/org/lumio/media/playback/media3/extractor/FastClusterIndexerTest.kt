package org.lumio.media.playback.media3.extractor

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

class FastClusterIndexerTest {

    private fun createVInt(value: Long): ByteArray {
        return when {
            value < 0x7F -> byteArrayOf((0x80 or value.toInt()).toByte())
            value < 0x3FFF -> byteArrayOf(
                (0x40 or ((value shr 8).toInt() and 0x3F)).toByte(),
                (value and 0xFF).toByte(),
            )
            value < 0x1FFFFF -> byteArrayOf(
                (0x20 or ((value shr 16).toInt() and 0x1F)).toByte(),
                ((value shr 8) and 0xFF).toByte(),
                (value and 0xFF).toByte(),
            )
            else -> byteArrayOf(
                (0x10 or ((value shr 24).toInt() and 0x0F)).toByte(),
                ((value shr 16) and 0xFF).toByte(),
                ((value shr 8) and 0xFF).toByte(),
                (value and 0xFF).toByte(),
            )
        }
    }

    private fun buildCluster(timecodeMs: Long, payloadSize: Int): ByteArray {
        // Timecode element: ID 0xE7 + VINT size + big endian timecode integer
        val tcValueBytes = ByteBuffer.allocate(4).putInt(timecodeMs.toInt()).array()
        val tcHeader = byteArrayOf(0xE7.toByte()) + createVInt(4) + tcValueBytes

        val payload = ByteArray(payloadSize) { 0xAA.toByte() }
        val clusterBody = tcHeader + payload

        // Cluster header: 0x1F43B675 + VINT size + body
        val clusterHeader = byteArrayOf(0x1F.toByte(), 0x43.toByte(), 0xB6.toByte(), 0x75.toByte()) +
            createVInt(clusterBody.size.toLong())

        return clusterHeader + clusterBody
    }

    @Test
    fun index_parsesClustersCorrectly() {
        val tempFile = File.createTempFile("test_clusters", ".mkv")
        tempFile.deleteOnExit()

        val dummyHeader = ByteArray(128) { 0x00.toByte() }
        val cluster1 = buildCluster(timecodeMs = 0L, payloadSize = 256)
        val cluster2 = buildCluster(timecodeMs = 5_000L, payloadSize = 512)
        val cluster3 = buildCluster(timecodeMs = 10_000L, payloadSize = 1024)

        FileOutputStream(tempFile).use { fos ->
            fos.write(dummyHeader)
            fos.write(cluster1)
            fos.write(cluster2)
            fos.write(cluster3)
        }

        val index = FastClusterIndexer.index(tempFile)

        assertThat(index).isNotNull()
        assertThat(index!!.timesUs.size).isEqualTo(3)

        // Verifying timestamps (ms * 1000 = us)
        assertThat(index.timesUs[0]).isEqualTo(0L)
        assertThat(index.timesUs[1]).isEqualTo(5_000_000L)
        assertThat(index.timesUs[2]).isEqualTo(10_000_000L)

        // Verifying positions match the byte offsets in the file
        val c1Offset = 128L
        val c2Offset = c1Offset + cluster1.size
        val c3Offset = c2Offset + cluster2.size

        assertThat(index.positions[0]).isEqualTo(c1Offset)
        assertThat(index.positions[1]).isEqualTo(c2Offset)
        assertThat(index.positions[2]).isEqualTo(c3Offset)
        assertThat(index.durationUs).isEqualTo(10_000_000L)
        assertThat(index.firstClusterPosition).isEqualTo(c1Offset)
    }
}
