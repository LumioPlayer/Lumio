package org.lumio.core.model.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.lumio.core.model.playback.DecoderFailureKind.RUNTIME_FAILURE
import org.lumio.core.model.playback.DecoderFailureKind.TRANSIENT
import org.lumio.core.model.playback.DecoderFailureKind.UNSUPPORTED
import org.lumio.core.model.playback.DecoderPriority.AUTO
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
    fun `auto mode unsupported falls back to software`() {
        val decision = decide(requested = AUTO, current = HARDWARE)
        assertThat(decision).isInstanceOf(FallbackDecision.SwitchTo::class.java)
        assertThat((decision as FallbackDecision.SwitchTo).stage).isEqualTo(SOFTWARE)
        assertThat(decision.reason).isEqualTo("Hardware decoding unavailable for this video")
    }

    @Test
    fun `hardware requested gives up immediately on failure`() {
        val decision = decide(requested = HARDWARE, current = HARDWARE)
        assertThat(decision).isInstanceOf(FallbackDecision.GiveUp::class.java)
        assertThat((decision as FallbackDecision.GiveUp).reason)
            .isEqualTo("Hardware decoding failed and strict decoding is enabled")
    }

    @Test
    fun `software requested gives up immediately on failure`() {
        val decision = decide(requested = SOFTWARE, current = SOFTWARE, failure = RUNTIME_FAILURE)
        assertThat(decision).isInstanceOf(FallbackDecision.GiveUp::class.java)
        assertThat((decision as FallbackDecision.GiveUp).reason)
            .isEqualTo("Software decoding failed for this video")
    }

    @Test
    fun `auto mode gives up once software was already attempted`() {
        val decision = decide(
            requested = AUTO,
            current = SOFTWARE,
            attempted = setOf(HARDWARE, SOFTWARE),
        )
        assertThat(decision).isInstanceOf(FallbackDecision.GiveUp::class.java)
        assertThat((decision as FallbackDecision.GiveUp).reason)
            .isEqualTo("No decoder could play this video")
    }

    @Test
    fun `transient failure retries the same stage once`() {
        assertThat(decide(requested = AUTO, failure = TRANSIENT, transientRetries = 0))
            .isEqualTo(FallbackDecision.RetrySameStage)
    }

    @Test
    fun `transient failure escalates after retry budget is spent`() {
        val decision = decide(
            requested = AUTO,
            current = HARDWARE,
            failure = TRANSIENT,
            transientRetries = DecoderFallbackPolicy.MAX_TRANSIENT_RETRIES,
        )
        assertThat((decision as FallbackDecision.SwitchTo).stage).isEqualTo(SOFTWARE)
    }

    @Test
    fun `strict mode gives up immediately even in auto mode`() {
        assertThat(decide(requested = AUTO, strict = true)).isInstanceOf(FallbackDecision.GiveUp::class.java)
        assertThat(decide(requested = HARDWARE, strict = true)).isInstanceOf(FallbackDecision.GiveUp::class.java)
        assertThat(decide(requested = SOFTWARE, strict = true)).isInstanceOf(FallbackDecision.GiveUp::class.java)
    }

    @Test
    fun `strict mode still retries a transient failure within budget`() {
        assertThat(decide(requested = AUTO, failure = TRANSIENT, strict = true))
            .isEqualTo(FallbackDecision.RetrySameStage)
    }

    @Test
    fun `every sequence of failures terminates within bounded steps`() {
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
