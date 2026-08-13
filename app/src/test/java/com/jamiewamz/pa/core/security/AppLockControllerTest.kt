package com.jamiewamz.pa.core.security

import com.jamiewamz.pa.core.settings.AppSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockControllerTest {
    @Test
    fun `immediate policy locks on background`() {
        val controller = AppLockController { 1_000L }
        controller.unlock()

        controller.onBackground(AppSettings(lockTimeoutMillis = 0L))

        assertTrue(controller.isLocked.value)
    }

    @Test
    fun `delayed policy remains open inside timeout then locks after timeout`() {
        var now = 1_000L
        val controller = AppLockController { now }
        val settings = AppSettings(lockTimeoutMillis = 30_000L)
        controller.unlock()
        controller.onBackground(settings)

        now += 20_000L
        controller.onForeground(settings)
        assertFalse(controller.isLocked.value)

        controller.onBackground(settings)
        now += 31_000L
        controller.onForeground(settings)
        assertTrue(controller.isLocked.value)
    }

    @Test
    fun `disabled biometric keeps app unlocked`() {
        val controller = AppLockController()
        controller.onForeground(AppSettings(biometricEnabled = false))
        assertFalse(controller.isLocked.value)
    }
}

