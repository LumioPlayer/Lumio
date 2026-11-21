package org.lumio.media.playback.media3

import androidx.media3.common.Player
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.lumio.core.model.playback.DecoderPriority

/** Covers the frame watchdog's stall gate and escalation policy, which cannot be run on a JVM. */
class WatchdogDecisionTest {

    private fun decide(
        lastTick: Boolean = true,
        stage: DecoderPriority = DecoderPriority.HARDWARE,
        firstFrameRendered: Boolean = false,
        timeProgressed: Boolean = false,
        failures: Int = 0,
        strict: Boolean = false,
    ) = decideStallAction(lastTick, stage, firstFrameRendered, timeProgressed, failures, strict)

    // --- isDecoderStall -------------------------------------------------------------------

    @Test
    fun `stall needs play intent, a surface, a playable state and buffered media`() {
        assertThat(isDecoderStall(true, true, Player.STATE_READY, 2_000L)).isTrue()
        assertThat(isDecoderStall(true, true, Player.STATE_BUFFERING, 2_000L)).isTrue()
    }

    @Test
    fun `paused player is never a stall`() {
        // Backgrounding the app pauses the player; that must not be read as a wedged decoder.
        assertThat(isDecoderStall(false, true, Player.STATE_READY, 10_000L)).isFalse()
    }

    @Test
    fun `detached surface is never a stall`() {
        assertThat(isDecoderStall(true, false, Player.STATE_READY, 10_000L)).isFalse()
    }

    @Test
    fun `idle and ended are never stalls`() {
        assertThat(isDecoderStall(true, true, Player.STATE_IDLE, 10_000L)).isFalse()
        assertThat(isDecoderStall(true, true, Player.STATE_ENDED, 10_000L)).isFalse()
    }

    @Test
    fun `insufficient buffer is not a stall`() {
        assertThat(isDecoderStall(true, true, Player.STATE_BUFFERING, 1_999L)).isFalse()
    }

    // --- decideStallAction ----------------------------------------------------------------

    @Test
    fun `nothing is decided before the final window`() {
        assertThat(decide(lastTick = false)).isEqualTo(StallAction.Wait)
    }

    @Test
    fun `a rendered frame is never a stall`() {
        // The regression this guards: resume after a rendered frame used to be invisible.
        assertThat(decide(firstFrameRendered = true)).isEqualTo(StallAction.Wait)
    }

    @Test
    fun `first hardware hang rebuilds the decoder instance without penalising the format`() {
        assertThat(decide(failures = 0)).isEqualTo(StallAction.RebuildSameStage)
        assertThat(decide(stage = DecoderPriority.AUTO, failures = 0)).isEqualTo(StallAction.RebuildSameStage)
    }

    @Test
    fun `second hardware hang escalates to software`() {
        // Exactly one rebuild per clip: the rebuilt decoder hanging again is the format's fault.
        assertThat(decide(failures = 1)).isEqualTo(StallAction.Escalate)
        assertThat(decide(failures = 2)).isEqualTo(StallAction.Escalate)
    }

    @Test
    fun `software hang escalates instead of rebuilding forever`() {
        assertThat(decide(stage = DecoderPriority.SOFTWARE, failures = 0))
            .isEqualTo(StallAction.Escalate)
    }

    @Test
    fun `strict mode never retries on its own`() {
        assertThat(decide(strict = true, failures = 0)).isEqualTo(StallAction.Escalate)
        assertThat(decide(stage = DecoderPriority.SOFTWARE, strict = true, failures = 0))
            .isEqualTo(StallAction.Escalate)
    }

    @Test
    fun `timeline moving before any retry means buffering, not a wedge`() {
        assertThat(decide(timeProgressed = true, failures = 0))
            .isEqualTo(StallAction.WaitAndForgetFrame)
    }

    @Test
    fun `timeline moving after a counted hang still acts instead of waiting forever`() {
        // The regression this guards: audio advancing with a frozen picture entered a window
        // that only waited, so a wedged decoder was detected and then never remediated.
        // A clock that keeps running after a hang has been counted is audio with no picture.
        assertThat(decide(timeProgressed = true, failures = 1))
            .isEqualTo(StallAction.Escalate)
    }
}
