package dev.oneos.launcher.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Which day a time is on, seen from now. Pure Kotlin. */
enum class Soon {
    Today, Tomorrow, Other;

    companion object {
        fun of(time: Long, now: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Soon {
            val day = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
            return when (day) {
                now.toLocalDate() -> Today
                now.toLocalDate().plusDays(1) -> Tomorrow
                else -> Other
            }
        }
    }
}
