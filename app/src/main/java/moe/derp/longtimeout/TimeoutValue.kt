package moe.derp.longtimeout

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToLong

object TimeoutValue {
    const val MIN_MILLIS = 60_000L
    const val MAX_MILLIS = 604_800_000L
    const val MAX_PROGRESS = 1000

    fun clamp(millis: Long): Long = millis.coerceIn(MIN_MILLIS, MAX_MILLIS)

    fun fromMinutes(minutes: Long): Long =
        (minutes.coerceIn(1L, 10_080L) * 60_000L)

    fun fromProgress(progress: Int): Long {
        if (progress <= 0) return MIN_MILLIS
        if (progress >= MAX_PROGRESS) return MAX_MILLIS
        val ratio = progress.toDouble() / MAX_PROGRESS
        return exp(ln(MIN_MILLIS.toDouble()) + ratio * ln(MAX_MILLIS.toDouble() / MIN_MILLIS)).roundToLong()
    }

    fun toProgress(millis: Long): Int {
        val value = clamp(millis).toDouble()
        val ratio = ln(value / MIN_MILLIS) / ln(MAX_MILLIS.toDouble() / MIN_MILLIS)
        return (ratio * MAX_PROGRESS).roundToLong().toInt().coerceIn(0, MAX_PROGRESS)
    }

    fun label(millis: Long): String {
        var seconds = clamp(millis) / 1000
        val days = seconds / 86_400
        seconds %= 86_400
        val hours = seconds / 3_600
        seconds %= 3_600
        val minutes = seconds / 60
        return buildList {
            if (days > 0) add("$days day${if (days == 1L) "" else "s"}")
            if (hours > 0) add("$hours hour${if (hours == 1L) "" else "s"}")
            if (minutes > 0) add("$minutes minute${if (minutes == 1L) "" else "s"}")
        }.joinToString(" ").ifEmpty { "1 minute" }
    }
}
