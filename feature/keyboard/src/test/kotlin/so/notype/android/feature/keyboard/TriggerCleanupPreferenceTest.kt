package so.notype.android.feature.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import so.notype.android.core.common.CleanupMode

class TriggerCleanupPreferenceTest {

    @Test
    fun inheritUsesGlobalModeAndOverridesTakePrecedence() {
        val session = TriggerCleanupSession()
        assertEquals(
            CleanupMode.PRESERVE_EXACT_WORDING,
            session.start(
                triggerMode = TriggerMode.HOLD,
                globalMode = CleanupMode.PRESERVE_EXACT_WORDING,
                holdPreference = TriggerCleanupPreference.INHERIT,
            ),
        )
        assertEquals(
            CleanupMode.CLEANUP,
            session.start(
                triggerMode = TriggerMode.TOGGLE,
                globalMode = CleanupMode.PRESERVE_EXACT_WORDING,
                togglePreference = TriggerCleanupPreference.CLEANUP,
            ),
        )
        session.reset()
        assertNull(session.activeMode)
    }
}
