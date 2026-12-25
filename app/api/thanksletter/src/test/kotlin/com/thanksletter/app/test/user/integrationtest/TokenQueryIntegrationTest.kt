package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.auth.JwtProperties
import com.thanksletter.modules.auth.cipher.TokenClaimCipher
import com.thanksletter.modules.auth.token.AccessTokenClaims
import com.thanksletter.modules.auth.token.TokenProvider
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 로그인 토큰 확인 통합 테스트")
internal class TokenQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val EXPIRED_TIME = -60
    }

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var jwtProperties: JwtProperties

    @Test
    @DisplayName(value = "로그인 세션이 있는 액세스 토큰이면 토큰의 사용자를 응답한다.")
    fun loginUserFindTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)

        assertEquals(USER_SEQ, loginUser.userSeq)
    }

    @Test
    @DisplayName(value = "액세스 토큰이 없으면 LoginRequiredException이 발생한다.")
    fun missingAccessTokenRejectionTest() {
        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = null)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "JWT 형식이 아닌 문자열로 요청하면 LoginRequiredException이 발생한다.")
    fun invalidAccessTokenRejectionTest() {
        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = "not-a-token")
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "액세스 토큰 대신 리프레시 토큰으로 요청하면 LoginRequiredException이 발생한다.")
    fun refreshTokenRejectionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.refreshToken)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "로그인 세션이 있어도 액세스 토큰이 만료됐으면 LoginRequiredException이 발생한다.")
    fun expiredAccessTokenRejectionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        val expiredTokenProvider = TokenProvider(
            jwtProperties = jwtProperties.copy(accessExpiredTime = EXPIRED_TIME),
            tokenClaimCipher = TokenClaimCipher(jwtProperties = jwtProperties)
        )
        val accessTokenClaims = AccessTokenClaims(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId
        )
        val expiredToken = expiredTokenProvider.createToken(accessTokenClaims = accessTokenClaims)

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = expiredToken.accessToken)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "액세스 토큰이 유효해도 로그인 세션이 삭제됐으면 LoginRequiredException이 발생한다.")
    fun deletedLoginSessionRejectionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        deleteLoginSession(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId
        )

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "로그인 세션이 있으면 로그인 세션 확인을 통과한다.")
    fun loginSessionValidationTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)

        assertDoesNotThrow {
            tokenQueryService.validateLoginSession(
                userSeq = loginUser.userSeq,
                sessionId = loginUser.sessionId
            )
        }
    }

    @Test
    @DisplayName(value = "로그아웃한 로그인 세션을 확인하면 LoginRequiredException이 발생한다.")
    fun loggedOutLoginSessionValidationTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = token.refreshToken)

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.validateLoginSession(
                userSeq = loginUser.userSeq,
                sessionId = loginUser.sessionId
            )
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }
}
