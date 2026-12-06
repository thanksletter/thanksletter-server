package com.thanksletter.app.core.image.application

import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

object FileIdGenerator {

    private const val TIMESTAMP_SHIFT = 16
    private const val VERSION_BITS = 0x7000L
    private const val RANDOM_A_MASK = 0x0FFFL
    private const val RANDOM_B_MASK = 0x3FFF_FFFF_FFFF_FFFFL
    private const val VARIANT_BITS = Long.MIN_VALUE
    private val secureRandom = SecureRandom()

    fun generate(createdAt: Instant): String {
        val mostSignificantBits = (createdAt.toEpochMilli() shl TIMESTAMP_SHIFT) or VERSION_BITS or (secureRandom.nextLong() and RANDOM_A_MASK)
        val leastSignificantBits = (secureRandom.nextLong() and RANDOM_B_MASK) or VARIANT_BITS
        val uuid = UUID(
            mostSignificantBits,
            leastSignificantBits
        )
        return uuid.toString()
    }
}
