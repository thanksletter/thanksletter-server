package com.thanksletter.storage.memory.core.user

object LoginSessionKeys {
    const val REFRESH_TOKEN = "refreshToken"
    const val PREVIOUS_REFRESH_TOKEN = "previousRefreshToken"
    const val PREVIOUS_REFRESH_TOKEN_EXPIRES_AT = "previousRefreshTokenExpiresAt"

    private const val LOGIN_SESSION_KEY_PREFIX = "login-session"

    fun createLoginSessionKey(
        userSeq: Long,
        sessionId: String
    ): String {
        return "$LOGIN_SESSION_KEY_PREFIX:$userSeq:$sessionId"
    }
}
