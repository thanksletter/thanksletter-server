package com.thanksletter.modules.auth.token

data class AccessTokenClaims(
    val userSeq: Long,
    val sessionId: String
)
