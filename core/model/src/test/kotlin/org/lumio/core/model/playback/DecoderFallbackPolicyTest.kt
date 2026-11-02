package org.lumio.core.model.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.lumio.core.model.playback.DecoderFailureKind.RUNTIME_FAILURE
import org.lumio.core.model.playback.DecoderFailureKind.TRANSIENT
import org.lumio.core.model.playback.DecoderFailureKind.UNSUPPORTED
import org.lumio.core.model.playback.DecoderPriority.HARDWARE
import org.lumio.core.model.playback.DecoderPriority.SOFTWARE

class DecoderFallbackPolicyTest {

    private fun decide(
        requested: DecoderPriority,
        current: DecoderPriority = requested,
        attempted: Set<DecoderPriority> = emptySet(),
        transientRetries: Int = 0,
        failure: DecoderFailureKind = UNSUPPORTED,
        strict: Boolean = false,
    ) = DecoderFallbackPolicy.decide(requested, current, attempted, transientRetries, failure, strict)

    @Test
    fun `hardware unsupported falls back to software`() {
        val decision = decide(requested = HARDWARE)
        assertThat(decision).isInstanceOf(FallbackDecision.SwitchTo::class.java)
        assertThat((decision as FallbackDecision.SwitchTo).stage).isEqualTo(SOFTWARE)
    }

    @Test
    fun `software failure falls back to hardware`() {
        val decision = decide(requested = SOFTWARE, failure = RUNTIME_FAILURE)
        assertThat((decision as FallbackDecision.SwitchTo).stage).isEqualTo(HARDWARE)
    }

    @Test
    fun `runtime failure behaves like unsupported`() {
        val decision = decide(requested = HARDWARE, failure = RUNTIME_FAILURE)
        assertThat((decision as FallbackDecision.SwitchTo).stage).isEqualTo(SOFTWARE)
    }

    @Test
    fun `both stages failing gives up instead of looping`() {
        val decision = decide(
            requested = HARDWARE,
            current = SOFTWARE,
            attempted = setOf(HARDWARE),
        )
        assertThat(decision).isInstanceOf(FallbackDecision.GiveUp::class.java)
    }

    @Test
    fun `fallback never returns to a stage already attempted`() {
        // Requested software, fell back to hardware, hardware fails too: nothing left.
        val decision = decide(
            requested = SOFTWARE,
            current = HARDWARE,
            attempted = setOf(SOFTWARE),
        )
        assertThat(decision).isInstanceOf(FallbackDecision.GiveUp::class.java)
    }

    @Test
    fun `transient failure retries the same stage once`() {
        assertThat(decide(requested = HARDWARE, failure = TRANSIENT, transientRetries = 0))
            .isEqualTo(FallbackDecision.RetrySameStage)
    }

    @Test
    fun `transient failure escalates after retry budget is spent`() {
        val decision = decide(
            requested = HARDWARE,
            failure = TRANSIENT,
            transientRetries = DecoderFallbackPolicy.MAX_TRANSIENT_RETRIES,
        )
        assertThat((decision as FallbackDecision.SwitchTo).stage).isEqualTo(SOFTWARE)
    }

    @Test
    fun `strict mode never leaves the requested stage`() {
        assertThat(decide(requested = HARDWARE, strict = true)).isInstanceOf(FallbackDecision.GiveUp::class.java)
        assertThat(decide(requested = SOFTWARE, strict = true)).isInstanceOf(FallbackDecision.GiveUp::class.java)
    }

    @Test
    fun `strict mode still retries a transient failure`() {
        assertThat(decide(requested = HARDWARE, failure = TRANSIENT, strict = true))
            .isEqualTo(FallbackDecision.RetrySameStage)
    }

    @Test
    fun `every sequence of failures terminates within two switches`() {
        for (requested in DecoderPriority.entries) {
            for (failure in DecoderFailureKind.entries) {
                var current = requested
                val attempted = mutableSetOf<DecoderPriority>()
                var transient = 0
                var steps = 0
                while (steps < 10) {
                    val d = DecoderFallbackPolicy.decide(requested, current, attempted, transient, failure, strict = false)
                    steps++
                    when (d) {
                        is FallbackDecision.RetrySameStage -> transient++
                        is FallbackDecision.SwitchTo -> {
                            attempted += current
                            current = d.stage
                            transient = 0
                        }
                        is FallbackDecision.GiveUp -> break
                    }
                }
                assertThat(steps).isLessThan(10)
            }
        }
    }
}
