package com.thanksletter.domain.image

import java.time.Duration
import java.time.Instant

object ImageUploadRetention {

    val UNATTACHED_PERIOD: Duration = Duration.ofDays(1)

    fun calculateUnattachedExpiredBefore(now: Instant): Instant {
        return now.minus(UNATTACHED_PERIOD)
    }
}
