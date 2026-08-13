package com.jamiewamz.pa.feature.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RootCommandTest {
    @Test
    fun `package commands accept a valid Android application id`() {
        assertEquals(
            "am force-stop com.example.social",
            RootCommand.ForceStop("com.example.social").shell,
        )
    }

    @Test
    fun `package commands reject shell metacharacters`() {
        assertThrows(IllegalArgumentException::class.java) {
            RootCommand.ForceStop("com.example.app; reboot")
        }
    }
}

