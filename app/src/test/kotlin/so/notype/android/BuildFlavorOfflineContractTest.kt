package so.notype.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies build-flavor identity contracts across both `standard` and `offlineOnly`
 * unit-test tasks executed in CI.
 */
class BuildFlavorOfflineContractTest {

    @Test
    fun flavorAndApplicationIdMatchExpectedOfflinePolicy() {
        val flavor = BuildConfig.FLAVOR
        assertTrue("Unexpected flavor: $flavor", flavor == "standard" || flavor == "offlineOnly")
        if (flavor == "offlineOnly") {
            assertEquals("so.notype.android.offline", BuildConfig.APPLICATION_ID)
            assertTrue(BuildConfig.VERSION_NAME.endsWith("-offline"))
        } else {
            assertEquals("so.notype.android", BuildConfig.APPLICATION_ID)
        }
    }
}
