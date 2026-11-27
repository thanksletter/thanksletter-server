package com.thanksletter.modules.auth.token

data class ThanksLetterToken(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresInSeconds: Int,
    val refreshTokenExpiresInSeconds: Int
) {

    override fun toString(): String {
        return "ThanksLetterToken(accessToken=[REDACTED], refreshToken=[REDACTED])"
    }
}
