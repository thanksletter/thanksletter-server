package com.thanksletter.modules.auth.token

import java.time.Duration

data class ThanksLetterToken(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresInSeconds: Int,
    val refreshTokenExpiresInSeconds: Int
) {

    val accessTokenExpiresIn: Duration
        get() = Duration.ofSeconds(accessTokenExpiresInSeconds.toLong())

    val refreshTokenExpiresIn: Duration
        get() = Duration.ofSeconds(refreshTokenExpiresInSeconds.toLong())

    override fun toString(): String {
        return "ThanksLetterToken(accessToken=[REDACTED], refreshToken=[REDACTED])"
    }
}
