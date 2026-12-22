package so.notype.android.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RetentionPolicyTest {
    @Test
    fun noneDoesNotSaveAndPrunesEverything() {
        assertFalse(RetentionPolicy.NONE.savesHistory)
        assertEquals(Long.MAX_VALUE, RetentionPolicy.NONE.pruneCutoffEpochMs(1_000_000_000L))
    }

    @Test
    fun unlimitedSavesAndNeverPrunes() {
        assertTrue(RetentionPolicy.UNLIMITED.savesHistory)
        assertNull(RetentionPolicy.UNLIMITED.pruneCutoffEpochMs(1_000_000_000L))
    }

    @Test
    fun sevenAndThirtyDayCutoffsComputeExpectedBoundaries() {
        val now = 40L * RetentionPolicy.MILLIS_PER_DAY
        assertTrue(RetentionPolicy.SEVEN_DAYS.savesHistory)
        assertEquals(33L * RetentionPolicy.MILLIS_PER_DAY, RetentionPolicy.SEVEN_DAYS.pruneCutoffEpochMs(now))
        assertEquals(10L * RetentionPolicy.MILLIS_PER_DAY, RetentionPolicy.THIRTY_DAYS.pruneCutoffEpochMs(now))
    }

    @Test
    fun cutoffClampsAtZeroForEarlyTimestamps() {
        assertEquals(0L, RetentionPolicy.SEVEN_DAYS.pruneCutoffEpochMs(1_000L))
        assertEquals(0L, RetentionPolicy.THIRTY_DAYS.pruneCutoffEpochMs(0L))
    }

    @Test
    fun fromNameDefaultsSafelyToThirtyDays() {
        assertEquals(RetentionPolicy.SEVEN_DAYS, RetentionPolicy.fromName("SEVEN_DAYS"))
        assertEquals(RetentionPolicy.NONE, RetentionPolicy.fromName("NONE"))
        assertEquals(RetentionPolicy.THIRTY_DAYS, RetentionPolicy.fromName(null))
        assertEquals(RetentionPolicy.THIRTY_DAYS, RetentionPolicy.fromName("UNKNOWN_POLICY"))
    }
}
