package com.thanksletter.domain.note

import java.time.Duration
import java.time.Instant

object NoteRetention {

    val TRASH_PERIOD: Duration = Duration.ofDays(30)

    val DRAFT_PERIOD: Duration = Duration.ofDays(90)

    fun calculateDraftExpiredBefore(now: Instant): Instant {
        return now.minus(DRAFT_PERIOD)
    }

    fun calculateTrashExpiresAt(trashedAt: Instant): Instant {
        return trashedAt.plus(TRASH_PERIOD)
    }

    fun calculateTrashExpiredBefore(now: Instant): Instant {
        return now.minus(TRASH_PERIOD)
    }
}
