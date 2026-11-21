package com.thanksletter.admin.core.user.presentation.response

import com.thanksletter.modules.auth.token.ThanksLetterToken

class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresInSeconds: Int,
    val refreshTokenExpiresInSeconds: Int
) {

    companion object {
        fun from(thanksLetterToken: ThanksLetterToken): TokenResponse {
            return TokenResponse(
                accessToken = thanksLetterToken.accessToken,
                refreshToken = thanksLetterToken.refreshToken,
                accessTokenExpiresInSeconds = thanksLetterToken.accessTokenExpiresInSeconds,
                refreshTokenExpiresInSeconds = thanksLetterToken.refreshTokenExpiresInSeconds
            )
        }
    }

    override fun toString(): String {
        return "TokenResponse(accessToken=[REDACTED], refreshToken=[REDACTED])"
    }
}
