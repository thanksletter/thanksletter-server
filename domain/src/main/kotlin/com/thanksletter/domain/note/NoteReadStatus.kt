package com.thanksletter.domain.note

import java.time.Duration
import java.time.Instant

enum class NoteReadStatus {
    NEW,
    UNREAD,
    READ;

    companion object {
        val NEW_PERIOD: Duration = Duration.ofDays(7)

        fun of(
            receivedAt: Instant,
            readAt: Instant?,
            now: Instant
        ): NoteReadStatus {
            if (readAt != null) {
                return READ
            }
            val newUntil = receivedAt.plus(NEW_PERIOD)
            if (now.isBefore(newUntil)) {
                return NEW
            }
            return UNREAD
        }
    }
}
