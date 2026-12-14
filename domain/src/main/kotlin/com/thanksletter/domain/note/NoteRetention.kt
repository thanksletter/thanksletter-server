package com.thanksletter.domain.note

import java.time.Duration
import java.time.Instant

object NoteRetention {

    val TRASH_PERIOD: Duration = Duration.ofDays(30)

    fun calculateTrashExpiresAt(trashedAt: Instant): Instant {
        return trashedAt.plus(TRASH_PERIOD)
    }

    fun calculateTrashExpiredBefore(now: Instant): Instant {
        return now.minus(TRASH_PERIOD)
    }
}
