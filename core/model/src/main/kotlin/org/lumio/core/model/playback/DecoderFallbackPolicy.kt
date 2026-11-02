package org.lumio.core.model.playback

/** Why a video decoder could not play a stream. */
enum class DecoderFailureKind {
    /** Resource contention that is expected to clear (codec reclaimed, transient codec error). */
    TRANSIENT,

    /** The decoder (or any decoder of this stage) cannot handle this format. */
    UNSUPPORTED,

    /** The decoder started but failed while decoding, or never produced output. */
    RUNTIME_FAILURE,
}

sealed interface FallbackDecision {
    /** Retry the same stage (a fresh decoder and surface). */
    data object RetrySameStage : FallbackDecision

    /** Move to [stage]. */
    data class SwitchTo(val stage: DecoderPriority, val reason: String) : FallbackDecision

    /** Nothing left to try; surface the error. */
    data class GiveUp(val reason: String) : FallbackDecision
}

/**
 * Pure decision logic for decoder failures. No Android or Media3 dependency, so it is unit-testable.
 *
 * Rules:
 * - Transient failures are retried on the same stage a bounded number of times first.
 * - With strict decoding the requested stage is never abandoned.
 * - Otherwise the requested stage is tried first, then the other stage, each at most once per media.
 */
object DecoderFallbackPolicy {

    const val MAX_TRANSIENT_RETRIES = 1

    fun decide(
        requested: DecoderPriority,
        current: DecoderPriority,
        attempted: Set<DecoderPriority>,
        transientRetries: Int,
        failure: DecoderFailureKind,
        strict: Boolean,
    ): FallbackDecision {
        if (failure == DecoderFailureKind.TRANSIENT && transientRetries < MAX_TRANSIENT_RETRIES) {
            return FallbackDecision.RetrySameStage
        }
        if (strict) {
            return FallbackDecision.GiveUp("${requested.label()} decoding failed and strict decoding is enabled")
        }
        val tried = attempted + current
        val next = listOf(requested, requested.opposite).firstOrNull { it !in tried }
            ?: return FallbackDecision.GiveUp("No decoder could play this video")
        val reason = when (next) {
            DecoderPriority.SOFTWARE -> "Hardware decoding unavailable for this video"
            DecoderPriority.HARDWARE -> "Software decoding failed for this video"
        }
        return FallbackDecision.SwitchTo(next, reason)
    }

    private fun DecoderPriority.label(): String = when (this) {
        DecoderPriority.HARDWARE -> "Hardware"
        DecoderPriority.SOFTWARE -> "Software"
    }
}
