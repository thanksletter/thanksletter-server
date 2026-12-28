package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.LoginSessionDeletedDto
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.dto.command.UserLoginSessionsDeletedDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.api.log.RequestLogAttributes.recordUserSeq
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.modules.auth.token.TokenProvider
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.memory.core.user.LoginSessionCommandRepository
import java.time.Duration
import java.util.UUID
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service

@Service
class TokenCommandService(
    private val tokenProvider: TokenProvider,
    private val loginSessionCommandRepository: LoginSessionCommandRepository,
    private val eventPublisher: ApplicationEventPublisher
) : TokenCommandUseCase {

    companion object {
        private val REFRESH_TOKEN_REUSE_GRACE_PERIOD: Duration = Duration.ofSeconds(10)
    }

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

    override fun reissueToken(refreshToken: String?): ThanksLetterToken {
        if (refreshToken.isNullOrBlank()) {
            throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
        }
        val refreshTokenClaims = tokenProvider.findRefreshTokenClaims(refreshToken = refreshToken)
            ?: throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
        recordUserSeq(userSeq = refreshTokenClaims.userSeq)
        val token = tokenProvider.createToken(accessTokenClaims = refreshTokenClaims)
        val issuedRefreshToken = loginSessionCommandRepository.replaceRefreshToken(
            userSeq = refreshTokenClaims.userSeq,
            sessionId = refreshTokenClaims.sessionId,
            currentRefreshToken = refreshToken,
            newRefreshToken = token.refreshToken,
            expiration = token.refreshTokenExpiresIn,
            reuseGracePeriod = REFRESH_TOKEN_REUSE_GRACE_PERIOD
        )
        if (issuedRefreshToken == null) {
            deleteLoginSession(
                userSeq = refreshTokenClaims.userSeq,
                sessionId = refreshTokenClaims.sessionId
            )
            throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
        }
        return token.copy(refreshToken = issuedRefreshToken)
    }

    override fun deleteLoginSessionByRefreshToken(refreshToken: String?) {
        if (refreshToken.isNullOrBlank()) {
            return
        }
        val refreshTokenClaims = tokenProvider.findRefreshTokenClaims(refreshToken = refreshToken) ?: return
        recordUserSeq(userSeq = refreshTokenClaims.userSeq)
        deleteLoginSession(
            userSeq = refreshTokenClaims.userSeq,
            sessionId = refreshTokenClaims.sessionId
        )
    }

    override fun deleteAllLoginSessionsByUserSeq(userSeq: Long) {
        loginSessionCommandRepository.deleteAllByUserSeq(userSeq = userSeq)
        eventPublisher.publishEvent(UserLoginSessionsDeletedDto(userSeq = userSeq))
    }

    override fun updateAgreedTermsVersions(
        tlUser: ThanksLetterUser,
        agreedTermsVersions: String
    ) {
        loginSessionCommandRepository.updateAgreedTermsVersions(
            userSeq = tlUser.userSeq,
            sessionId = tlUser.sessionId,
            agreedTermsVersions = agreedTermsVersions
        )
    }

    private fun deleteLoginSession(
        userSeq: Long,
        sessionId: String
    ) {
        loginSessionCommandRepository.deleteByUserSeqAndSessionId(
            userSeq = userSeq,
            sessionId = sessionId
        )
        val loginSessionDeleted = LoginSessionDeletedDto(
            userSeq = userSeq,
            sessionId = sessionId
        )
        eventPublisher.publishEvent(loginSessionDeleted)
    }
}
