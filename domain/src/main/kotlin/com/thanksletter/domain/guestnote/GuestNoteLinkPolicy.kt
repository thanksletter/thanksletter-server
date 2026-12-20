package com.thanksletter.domain.guestnote

import java.time.Duration
import java.time.Instant

object GuestNoteLinkPolicy {

    val LINK_VALID_DURATION: Duration = Duration.ofDays(30)

    fun calculateExpiresAt(now: Instant): Instant {
        return now.plus(LINK_VALID_DURATION)
    }

    fun isExpired(
        expiresAt: Instant,
        now: Instant
    ): Boolean {
        return !now.isBefore(expiresAt)
    }
}
