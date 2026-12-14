package com.thanksletter.domain.note

import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset.UTC

object NoteRetention {

    val TRASH_PERIOD: Duration = Duration.ofDays(30)
    val DRAFT_PERIOD: Duration = Duration.ofDays(90)
    private const val SENT_PERIOD_YEARS = 3L

    fun calculateDraftExpiredBefore(now: Instant): Instant {
        return now.minus(DRAFT_PERIOD)
    }

    fun calculateTrashExpiresAt(trashedAt: Instant): Instant {
        return trashedAt.plus(TRASH_PERIOD)
    }

    fun calculateTrashExpiredBefore(now: Instant): Instant {
        return now.minus(TRASH_PERIOD)
    }

    fun calculateSentExpiredBefore(now: Instant): Instant {
        return now.atZone(UTC)
            .minusYears(SENT_PERIOD_YEARS)
            .toInstant()
    }
}
