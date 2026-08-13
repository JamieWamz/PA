package com.jamiewamz.pa.core.work

import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AiWorkSchedulerTest {
    private val zone = ZoneId.of("Africa/Lusaka")

    @Test
    fun `schedules later hour on the same day`() {
        val now = ZonedDateTime.of(2026, 8, 13, 6, 30, 0, 0, zone)

        val delay = AiWorkScheduler.delayUntilNextRun(now, 7)

        assertEquals(Duration.ofMinutes(30), delay)
    }

    @Test
    fun `schedules tomorrow when requested hour has passed`() {
        val now = ZonedDateTime.of(2026, 8, 13, 18, 15, 0, 0, zone)

        val delay = AiWorkScheduler.delayUntilNextRun(now, 7)

        assertEquals(Duration.ofHours(12).plusMinutes(45), delay)
    }

    @Test
    fun `does not schedule immediately at the exact requested time`() {
        val now = ZonedDateTime.of(2026, 8, 13, 7, 0, 0, 0, zone)

        val delay = AiWorkScheduler.delayUntilNextRun(now, 7)

        assertEquals(Duration.ofDays(1), delay)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects invalid briefing hour`() {
        AiWorkScheduler.delayUntilNextRun(ZonedDateTime.now(zone), 24)
    }
}
