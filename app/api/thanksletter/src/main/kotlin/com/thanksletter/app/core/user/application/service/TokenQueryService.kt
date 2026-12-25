package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.dto.query.LoginSessionDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.auth.token.TokenProvider
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.memory.core.user.LoginSessionQueryRepository
import org.springframework.stereotype.Service

@Service
class TokenQueryService(
    private val tokenProvider: TokenProvider,
    private val loginSessionQueryRepository: LoginSessionQueryRepository
) : TokenQueryUseCase {

    override fun findLoginUserByAccessToken(accessToken: String?): ThanksLetterUser {
        return findLoginSessionByAccessToken(accessToken = accessToken).tlUser
    }

    override fun findLoginSessionByAccessToken(accessToken: String?): LoginSessionDto {
        if (accessToken.isNullOrBlank()) {
            throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
        }
        val accessTokenClaims = tokenProvider.findAccessTokenClaims(accessToken = accessToken)
            ?: throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
        val loginSession = loginSessionQueryRepository.findByUserSeqAndSessionId(
            userSeq = accessTokenClaims.userSeq,
            sessionId = accessTokenClaims.sessionId
        ) ?: throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
        val tlUser = ThanksLetterUser.of(
            userSeq = accessTokenClaims.userSeq,
            sessionId = accessTokenClaims.sessionId
        )
        return LoginSessionDto(
            tlUser = tlUser,
            agreedTermsVersions = loginSession.agreedTermsVersions
        )
    }

    override fun validateLoginSession(
        userSeq: Long,
        sessionId: String
    ) {
        val loginSessionExists = loginSessionQueryRepository.existsByUserSeqAndSessionId(
            userSeq = userSeq,
            sessionId = sessionId
        )
        if (!loginSessionExists) {
            throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
        }
    }
}
