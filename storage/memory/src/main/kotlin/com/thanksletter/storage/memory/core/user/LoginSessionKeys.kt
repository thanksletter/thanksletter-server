package com.thanksletter.storage.memory.core.user

object LoginSessionKeys {
    const val REFRESH_TOKEN = "refreshToken"
    const val PREVIOUS_REFRESH_TOKEN = "previousRefreshToken"
    const val PREVIOUS_REFRESH_TOKEN_EXPIRES_AT = "previousRefreshTokenExpiresAt"
    const val AGREED_TERMS_VERSIONS = "agreedTermsVersions"

    private const val LOGIN_SESSION_KEY_PREFIX = "login-session"
    private const val USER_LOGIN_SESSIONS_KEY_PREFIX = "user-login-sessions"

    fun createLoginSessionKey(
        userSeq: Long,
        sessionId: String
    ): String {
        return "$LOGIN_SESSION_KEY_PREFIX:{$userSeq}:$sessionId"
    }

    fun createUserLoginSessionsKey(userSeq: Long): String {
        return "$USER_LOGIN_SESSIONS_KEY_PREFIX:{$userSeq}"
    }
}
