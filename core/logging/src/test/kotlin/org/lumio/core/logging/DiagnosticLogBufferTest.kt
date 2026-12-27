package org.lumio.core.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class DiagnosticLogBufferTest {

    @Test
    fun testWrapAroundAndCapacity() {
        val buffer = DiagnosticLogBuffer(capacity = 5)
        for (i in 1..10) {
            buffer.append(LogLevel.INFO, "Tag", "Message $i")
        }
        val entries = buffer.getEntries()
        assertEquals(5, entries.size)
        assertEquals("Message 6", entries[0].message)
        assertEquals("Message 7", entries[1].message)
        assertEquals("Message 8", entries[2].message)
        assertEquals("Message 9", entries[3].message)
        assertEquals("Message 10", entries[4].message)
    }

    @Test
    fun testChronologicalOrdering() {
        val buffer = DiagnosticLogBuffer(capacity = 10)
        buffer.append(LogLevel.DEBUG, "TagA", "First")
        buffer.append(LogLevel.INFO, "TagB", "Second")
        buffer.append(LogLevel.WARN, "TagC", "Third")

        val entries = buffer.getEntries()
        assertEquals(3, entries.size)
        assertEquals("First", entries[0].message)
        assertEquals(LogLevel.DEBUG, entries[0].level)
        assertEquals("Second", entries[1].message)
        assertEquals(LogLevel.INFO, entries[1].level)
        assertEquals("Third", entries[2].message)
        assertEquals(LogLevel.WARN, entries[2].level)
    }

    @Test
    fun testClear() {
        val buffer = DiagnosticLogBuffer(capacity = 10)
        buffer.append(LogLevel.INFO, "Tag", "Message")
        assertEquals(1, buffer.getEntries().size)

        buffer.clear()
        assertEquals(0, buffer.getEntries().size)
        assertTrue(buffer.dumpLogs().contains("Entries count: 0"))
    }

    @Test
    fun testDumpLogsFormatting() {
        val buffer = DiagnosticLogBuffer(
            capacity = 10,
            deviceInfoProvider = {
                mapOf(
                    "MANUFACTURER" to "Google",
                    "MODEL" to "Pixel 8",
                    "DEVICE" to "shiba",
                    "RELEASE" to "14",
                    "SDK_INT" to "34",
                    "HARDWARE" to "tensor",
                    "BOARD" to "shiba",
                )
            },
        )

        val ex = RuntimeException("Test exception message")
        buffer.append(LogLevel.ERROR, "CrashTag", "Fatal crash occurred", ex)

        val dump = buffer.dumpLogs()
        assertTrue(dump.contains("Manufacturer: Google"))
        assertTrue(dump.contains("Model: Pixel 8"))
        assertTrue(dump.contains("Device: shiba"))
        assertTrue(dump.contains("Android Release: 14"))
        assertTrue(dump.contains("SDK_INT: 34"))
        assertTrue(dump.contains("Hardware: tensor"))
        assertTrue(dump.contains("Board: shiba"))
        assertTrue(dump.contains("[E/CrashTag] Fatal crash occurred"))
        assertTrue(dump.contains("RuntimeException: Test exception message"))
    }

    @Test
    fun testThreadSafety() {
        val buffer = DiagnosticLogBuffer(capacity = 500)
        val threadCount = 10
        val writesPerThread = 200
        val executor = Executors.newFixedThreadPool(threadCount)
        val latch = CountDownLatch(threadCount)

        for (t in 0 until threadCount) {
            executor.submit {
                try {
                    for (i in 0 until writesPerThread) {
                        buffer.append(LogLevel.INFO, "Thread-$t", "Write-$i")
                    }
                } finally {
                    latch.countDown()
                }
            }
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS))
        executor.shutdown()

        val entries = buffer.getEntries()
        assertEquals(500, entries.size)
        val dump = buffer.dumpLogs()
        assertTrue(dump.isNotBlank())
    }
}
