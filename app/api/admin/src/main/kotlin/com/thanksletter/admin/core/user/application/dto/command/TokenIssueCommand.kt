package com.thanksletter.admin.core.user.application.dto.command

import com.thanksletter.modules.auth.token.AccessTokenClaims

data class TokenIssueCommand(val userSeq: Long) {

    fun toAccessTokenClaims(sessionId: String): AccessTokenClaims {
        return AccessTokenClaims(
            userSeq = userSeq,
            sessionId = sessionId
        )
    }
}
