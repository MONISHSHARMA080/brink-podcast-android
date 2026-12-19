package com.brink.podcast.ui.designsystem.components

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Formats a duration in milliseconds as `H:MM:SS` when >= 1 hour, or `M:SS` otherwise.
 */
fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

/**
 * Formats a chapter start timestamp in strict `H:MM:SS` tabular format (e.g. `0:00:00`, `0:14:32`).
 */
fun formatChapterTimestamp(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}

/**
 * Formats remaining episode time adjusted by playback [speed], e.g. `"1h 12m left"`,
 * `"24m left"`, or `"45s left"`.
 */
fun formatRemaining(ms: Long, speed: Float = 1f): String {
    val safeSpeed = speed.coerceAtLeast(0.25f)
    val adjustedMs = (ms.coerceAtLeast(0L) / safeSpeed).roundToLong()
    val totalSeconds = (adjustedMs / 1_000L).coerceAtLeast(0L)
    if (totalSeconds <= 0L) return "Done"
    if (totalSeconds < 60L) return "${totalSeconds}s left"

    val totalMinutes = (totalSeconds + 30L) / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m left"
        hours > 0L -> "${hours}h left"
        else -> "${minutes}m left"
    }
}

/**
 * Compact duration label for Brink inline progress play capsules, e.g. `"20 min"` or `"1h 35m"`.
 */
fun formatCapsuleMinutes(ms: Long, speed: Float = 1f): String {
    val safeSpeed = speed.coerceAtLeast(0.25f)
    val adjustedMs = (ms.coerceAtLeast(0L) / safeSpeed).roundToLong()
    val totalSeconds = (adjustedMs / 1_000L).coerceAtLeast(0L)
    if (totalSeconds <= 0L) return "Done"
    if (totalSeconds < 60L) return "${totalSeconds}s"

    val totalMinutes = (totalSeconds + 30L) / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "$minutes min"
    }
}

/**
 * Formats remaining episode time for hero capsule buttons, e.g. `"20 min left"` or `"1h 15m left"`.
 */
fun formatHeroRemaining(ms: Long, speed: Float = 1f): String {
    val safeSpeed = speed.coerceAtLeast(0.25f)
    val adjustedMs = (ms.coerceAtLeast(0L) / safeSpeed).roundToLong()
    val totalSeconds = (adjustedMs / 1_000L).coerceAtLeast(0L)
    if (totalSeconds <= 0L) return "Play again"
    if (totalSeconds < 60L) return "${totalSeconds}s left"

    val totalMinutes = (totalSeconds + 30L) / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m left"
        hours > 0L -> "${hours}h left"
        else -> "$minutes min left"
    }
}

/**
 * Formats an editorial episode duration such as `"4h 51 min"` or `"42 min"`.
 */
fun formatEditorialDuration(ms: Long): String {
    val totalMinutes = ((ms.coerceAtLeast(0L) / 1_000L) + 30L) / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h $minutes min"
        hours > 0L -> "${hours}h"
        minutes > 0L -> "$minutes min"
        else -> "1 min"
    }
}

/**
 * Formats an epoch timestamp as a short editorial date such as `"3 May"`.
 */
private val EditorialDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.US).withZone(ZoneOffset.UTC)

fun formatEditorialDate(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return EditorialDateFormatter.format(Instant.ofEpochMilli(epochMs))
}
