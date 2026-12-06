package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.modules.auth.token.TokenProvider
import com.thanksletter.storage.memory.core.user.LoginSessionCommandRepository
import java.util.UUID
import org.springframework.stereotype.Service

@Service
class TokenCommandService(
    private val tokenProvider: TokenProvider,
    private val loginSessionCommandRepository: LoginSessionCommandRepository
) : TokenCommandUseCase {

    override fun issueToken(command: TokenIssueCommand): ThanksLetterToken {
        val sessionId = UUID.randomUUID().toString()
        val token = tokenProvider.createToken(accessTokenClaims = command.toAccessTokenClaims(sessionId = sessionId))
        loginSessionCommandRepository.save(
            userSeq = command.userSeq,
            sessionId = sessionId,
            refreshToken = token.refreshToken,
            expiration = token.refreshTokenExpiresIn
        )
        return token
    }

    override fun deleteLoginSessionByRefreshToken(refreshToken: String?) {
        if (refreshToken.isNullOrBlank()) {
            return
        }
        val refreshTokenClaims = tokenProvider.findRefreshTokenClaims(refreshToken = refreshToken) ?: return
        loginSessionCommandRepository.deleteByUserSeqAndSessionId(
            userSeq = refreshTokenClaims.userSeq,
            sessionId = refreshTokenClaims.sessionId
        )
    }
}
