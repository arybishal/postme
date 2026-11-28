package com.postme.app

import com.postme.app.update.UpdateManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManagerTest {

    @Test
    fun detectsNewerVersions() {
        assertTrue(UpdateManager.isNewer("1.0.2", "1.0.1"))
        assertTrue(UpdateManager.isNewer("1.1", "1.0.9"))
        assertTrue(UpdateManager.isNewer("1.0.10", "1.0.9"))
        assertTrue(UpdateManager.isNewer("2.0.0", "1.9.9"))
    }

    @Test
    fun ignoresSameOrOlderVersions() {
        assertFalse(UpdateManager.isNewer("1.0.1", "1.0.1"))
        assertFalse(UpdateManager.isNewer("1.0.0", "1.0.1"))
        assertFalse(UpdateManager.isNewer("0.9", "1.0"))
    }
}
