package com.thanksletter.app.common.generator

import java.security.SecureRandom
import org.springframework.stereotype.Component

@Component
class RandomStringGenerator {

    companion object {
        private const val ALPHANUMERIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    }

    private val secureRandom = SecureRandom()

    fun generateAlphanumeric(length: Int): String {
        val randomString = (1..length)
            .map { ALPHANUMERIC[secureRandom.nextInt(ALPHANUMERIC.length)] }
            .joinToString(separator = "")
        return randomString
    }
}
