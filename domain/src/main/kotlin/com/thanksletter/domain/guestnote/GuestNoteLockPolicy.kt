package com.thanksletter.domain.guestnote

import java.time.Duration
import java.time.Instant

object GuestNoteLockPolicy {

    const val MAX_FAILED_ATTEMPTS = 5
    val LOCK_DURATION: Duration = Duration.ofMinutes(30)

    fun calculateLockedUntil(now: Instant): Instant {
        return now.plus(LOCK_DURATION)
    }

    fun isLocked(
        lockedUntil: Instant?,
        now: Instant
    ): Boolean {
        return lockedUntil != null && now.isBefore(lockedUntil)
    }
}
