package com.thanksletter.domain.user

import java.security.SecureRandom
import java.time.Duration
import java.time.Instant

object UserUidGenerator {

    private const val MAX_ATTEMPTS = 10
    private const val RADIX = 36
    private const val PART_LENGTH = 3
    private const val RANDOM_BOUND = 46_656
    private const val TIME_SLOT_HOURS = 6
    private val BASE_TIME = Instant.parse("2026-01-01T00:00:00Z")
    private val secureRandom = SecureRandom()

    fun generate(createdAt: Instant): String {
        val timeSlot = Duration.between(BASE_TIME, createdAt).toHours() / TIME_SLOT_HOURS
        return encode(value = timeSlot) + encode(value = secureRandom.nextInt(RANDOM_BOUND).toLong())
    }

    fun generateUnique(
        createdAt: Instant,
        isTaken: (String) -> Boolean
    ): String? {
        return generateSequence { generate(createdAt = createdAt) }
            .take(n = MAX_ATTEMPTS)
            .firstOrNull { uid -> !isTaken(uid) }
    }

    private fun encode(value: Long): String {
        return value.toString(radix = RADIX)
            .uppercase()
            .padStart(
                length = PART_LENGTH,
                padChar = '0'
            )
    }
}
