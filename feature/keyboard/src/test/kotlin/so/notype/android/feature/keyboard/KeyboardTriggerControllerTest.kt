package so.notype.android.feature.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyboardTriggerControllerTest {

    @Test
    fun holdStartsOnDownAndStopsOnUp() {
        val controller = KeyboardTriggerController()
        assertEquals(
            TriggerAction.Start(TriggerMode.HOLD),
            controller.handle(TriggerEvent.HOLD_DOWN, isTranscribing = false, nowMs = 100L),
        )
        assertEquals(
            TriggerAction.Stop,
            controller.handle(TriggerEvent.HOLD_UP, isTranscribing = false, nowMs = 900L),
        )
        assertNull(controller.activeMode)
    }

    @Test
    fun toggleStartsAndStopsOnSecondTap() {
        val controller = KeyboardTriggerController()
        assertEquals(
            TriggerAction.Start(TriggerMode.TOGGLE),
            controller.handle(TriggerEvent.TOGGLE_TAP, isTranscribing = false),
        )
        assertEquals(
            TriggerAction.Stop,
            controller.handle(TriggerEvent.TOGGLE_TAP, isTranscribing = false),
        )
        assertNull(controller.activeMode)
    }

    @Test
    fun doubleTapShortHoldLatchesToToggleMode() {
        val controller = KeyboardTriggerController()
        assertEquals(
            TriggerAction.Start(TriggerMode.HOLD),
            controller.handle(TriggerEvent.HOLD_DOWN, isTranscribing = false, doubleTapToLatchEnabled = true, nowMs = 100L),
        )
        assertEquals(
            TriggerAction.AwaitDoubleTap(KeyboardTriggerController.DOUBLE_TAP_WINDOW_MS),
            controller.handle(TriggerEvent.HOLD_UP, isTranscribing = false, doubleTapToLatchEnabled = true, nowMs = 250L),
        )
        assertEquals(
            TriggerAction.SwitchedToToggle,
            controller.handle(TriggerEvent.HOLD_DOWN, isTranscribing = false, doubleTapToLatchEnabled = true, nowMs = 350L),
        )
        assertEquals(TriggerMode.TOGGLE, controller.activeMode)
        assertNull(controller.handle(TriggerEvent.HOLD_UP, isTranscribing = false, nowMs = 420L))
        assertEquals(TriggerAction.Stop, controller.handle(TriggerEvent.HOLD_DOWN, isTranscribing = false, nowMs = 900L))
    }

    @Test
    fun doubleTapTimeoutStopsRecording() {
        val controller = KeyboardTriggerController()
        controller.handle(TriggerEvent.HOLD_DOWN, isTranscribing = false, doubleTapToLatchEnabled = true, nowMs = 0L)
        controller.handle(TriggerEvent.HOLD_UP, isTranscribing = false, doubleTapToLatchEnabled = true, nowMs = 120L)
        assertEquals(TriggerAction.Stop, controller.handleDoubleTapTimeout())
        assertNull(controller.activeMode)
    }

    @Test
    fun ignoresStartTriggersWhileTranscribing() {
        val controller = KeyboardTriggerController()
        assertNull(controller.handle(TriggerEvent.HOLD_DOWN, isTranscribing = true))
        assertNull(controller.handle(TriggerEvent.TOGGLE_TAP, isTranscribing = true))
    }
}
