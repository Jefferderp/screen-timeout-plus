package moe.derp.longtimeout

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeoutValueTest {
    @Test fun `minimum is one minute`() {
        assertEquals(60_000L, TimeoutValue.MIN_MILLIS)
    }

    @Test fun `maximum is seven days`() {
        assertEquals(604_800_000L, TimeoutValue.MAX_MILLIS)
    }

    @Test fun `progress maps logarithmically to exact endpoints`() {
        assertEquals(TimeoutValue.MIN_MILLIS, TimeoutValue.fromProgress(0))
        assertEquals(TimeoutValue.MAX_MILLIS, TimeoutValue.fromProgress(1000))
    }

    @Test fun `milliseconds round trip through progress within one percent`() {
        val samples = listOf(60_000L, 300_000L, 3_600_000L, 86_400_000L, 604_800_000L)
        samples.forEach { millis ->
            val roundTrip = TimeoutValue.fromProgress(TimeoutValue.toProgress(millis))
            val relativeError = kotlin.math.abs(roundTrip - millis).toDouble() / millis
            assert(relativeError < 0.01) { "$millis became $roundTrip" }
        }
    }

    @Test fun `values clamp to supported range`() {
        assertEquals(TimeoutValue.MIN_MILLIS, TimeoutValue.clamp(1L))
        assertEquals(TimeoutValue.MAX_MILLIS, TimeoutValue.clamp(Long.MAX_VALUE))
    }

    @Test fun `exact minute input covers every minute in the range`() {
        assertEquals(60_000L, TimeoutValue.fromMinutes(1))
        assertEquals(90_000_000L, TimeoutValue.fromMinutes(1500))
        assertEquals(604_800_000L, TimeoutValue.fromMinutes(10080))
    }

    @Test fun `minute input clamps outside the range`() {
        assertEquals(60_000L, TimeoutValue.fromMinutes(0))
        assertEquals(604_800_000L, TimeoutValue.fromMinutes(10081))
    }

    @Test fun `labels retain minutes beyond one day`() {
        assertEquals("1 day 1 minute", TimeoutValue.label(86_460_000L))
    }

    @Test fun `labels use human readable units`() {
        assertEquals("1 minute", TimeoutValue.label(60_000L))
        assertEquals("1 hour 30 minutes", TimeoutValue.label(5_400_000L))
        assertEquals("2 days", TimeoutValue.label(172_800_000L))
        assertEquals("7 days", TimeoutValue.label(604_800_000L))
    }
}
