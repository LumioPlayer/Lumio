package org.lumio.nativelibass

import android.graphics.Bitmap

/**
 * NDK Bridge for libass high-fidelity ASS/SSA anime subtitle rendering (ADR-005).
 */
class LibassSubtitleRenderer {

    private var nativeHandle: Long = 0

    init {
        try {
            System.loadLibrary("ass_lumio")
            nativeHandle = nativeInit()
        } catch (e: UnsatisfiedLinkError) {
            // Optional native binary not bundled in basic flavor
        }
    }

    val isAvailable: Boolean
        get() = nativeHandle != 0L

    fun renderFrame(timeMs: Long, targetBitmap: Bitmap): Boolean {
        if (!isAvailable) return false
        return nativeRender(nativeHandle, timeMs, targetBitmap)
    }

    fun release() {
        if (isAvailable) {
            nativeRelease(nativeHandle)
            nativeHandle = 0
        }
    }

    private external fun nativeInit(): Long
    private external fun nativeRender(handle: Long, timeMs: Long, bitmap: Bitmap): Boolean
    private external fun nativeRelease(handle: Long)
}
