package com.thanksletter.app.core.user.presentation

import com.thanksletter.modules.auth.token.ThanksLetterToken
import java.time.Duration
import org.springframework.http.ResponseCookie

object LoginCookieFactory {

    const val LOGIN_STATE_COOKIE_NAME = "login_state"
    const val ACCESS_TOKEN_COOKIE_NAME = "TL_AT"
    const val REFRESH_TOKEN_COOKIE_NAME = "TL_RT"
    private const val LOGIN_STATE_COOKIE_PATH = "/api/auth/login"
    private const val ACCESS_TOKEN_COOKIE_PATH = "/api"
    private const val REFRESH_TOKEN_COOKIE_PATH = "/api/auth/refresh"
    private const val COOKIE_SAME_SITE = "Lax"

    fun createLoginStateCookie(
        state: String,
        maxAge: Duration
    ): ResponseCookie {
        return createCookie(
            name = LOGIN_STATE_COOKIE_NAME,
            value = state,
            path = LOGIN_STATE_COOKIE_PATH,
            maxAge = maxAge
        )
    }

    fun createExpiredLoginStateCookie(): ResponseCookie {
        return createCookie(
            name = LOGIN_STATE_COOKIE_NAME,
            value = "",
            path = LOGIN_STATE_COOKIE_PATH,
            maxAge = Duration.ZERO
        )
    }

    fun createExpiredAccessTokenCookie(): ResponseCookie {
        return createCookie(
            name = ACCESS_TOKEN_COOKIE_NAME,
            value = "",
            path = ACCESS_TOKEN_COOKIE_PATH,
            maxAge = Duration.ZERO
        )
    }

    fun createExpiredRefreshTokenCookie(): ResponseCookie {
        return createCookie(
            name = REFRESH_TOKEN_COOKIE_NAME,
            value = "",
            path = REFRESH_TOKEN_COOKIE_PATH,
            maxAge = Duration.ZERO
        )
    }

    fun createAccessTokenCookie(thanksLetterToken: ThanksLetterToken): ResponseCookie {
        return createCookie(
            name = ACCESS_TOKEN_COOKIE_NAME,
            value = thanksLetterToken.accessToken,
            path = ACCESS_TOKEN_COOKIE_PATH,
            maxAge = Duration.ofSeconds(thanksLetterToken.accessTokenExpiresInSeconds.toLong())
        )
    }

    fun createRefreshTokenCookie(thanksLetterToken: ThanksLetterToken): ResponseCookie {
        return createCookie(
            name = REFRESH_TOKEN_COOKIE_NAME,
            value = thanksLetterToken.refreshToken,
            path = REFRESH_TOKEN_COOKIE_PATH,
            maxAge = Duration.ofSeconds(thanksLetterToken.refreshTokenExpiresInSeconds.toLong())
        )
    }

    private fun createCookie(
        name: String,
        value: String,
        path: String,
        maxAge: Duration
    ): ResponseCookie {
        return ResponseCookie.from(
            name,
            value
        )
            .httpOnly(true)
            .secure(true)
            .sameSite(COOKIE_SAME_SITE)
            .path(path)
            .maxAge(maxAge)
            .build()
    }
}
