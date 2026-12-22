package so.notype.android.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingCaptureTimingTest {

    @Test
    fun reportsReadyOncePerGenerationOnlyAfterNonZeroRms() {
        val timing = RecordingCaptureTiming()
        val gen = timing.prepare()
        timing.start(startedAtNanos = 1_000L, generation = gen)

        assertNull(timing.recordingStartIfReady(0f))
        assertNull(timing.recordingStartIfReady(Float.NaN))

        val event = timing.recordingStartIfReady(0.05f)
        assertNotNull(event)
        assertEquals(gen, event!!.generation)
        assertEquals(1_000L, event.startedAtNanos)
        assertTrue(timing.isCurrent(event))

        // Must only fire once per session.
        assertNull(timing.recordingStartIfReady(0.2f))
    }

    @Test
    fun staleGenerationCannotStartOrRemainCurrent() {
        val timing = RecordingCaptureTiming()
        val gen1 = timing.prepare()
        timing.start(startedAtNanos = 100L, generation = gen1)
        val event1 = timing.recordingStartIfReady(0.1f)!!

        val gen2 = timing.prepare()
        assertFalse(timing.isCurrent(gen1))
        assertFalse(timing.isCurrent(event1))
        assertTrue(timing.isCurrent(gen2))

        // Stale start call must be ignored.
        timing.start(startedAtNanos = 999L, generation = gen1)
        assertNull(timing.recordingStartIfReady(0.5f))

        // Valid start succeeds.
        timing.start(startedAtNanos = 2_000L, generation = gen2)
        val event2 = timing.recordingStartIfReady(0.1f)!!
        assertEquals(2_000L, event2.startedAtNanos)
        assertEquals(gen2, event2.generation)
    }

    @Test
    fun invalidateClearsCurrentSession() {
        val timing = RecordingCaptureTiming()
        val gen = timing.prepare()
        timing.start(startedAtNanos = 50L, generation = gen)
        timing.invalidate()
        assertFalse(timing.isCurrent(gen))
        assertNull(timing.recordingStartIfReady(0.5f))
    }
}
