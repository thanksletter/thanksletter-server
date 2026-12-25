package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.user.TermsCode
import java.time.Duration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 로그인 세션 통합 테스트")
internal class TokenCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val NO_KEY_EXPIRATION = -2L
        private const val SHORT_EXPIRATION_SECONDS = 60L
    }

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @Test
    @DisplayName(value = "리프레시 토큰으로 로그아웃하면 같은 세션의 액세스 토큰으로 로그인 사용자를 확인할 수 없다.")
    fun logoutLoginSessionDeletionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = token.refreshToken)

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }
        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "리프레시 토큰으로 로그아웃해도 같은 사용자의 다른 로그인 세션은 유지된다.")
    fun otherLoginSessionKeepTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val logoutToken = tokenCommandService.issueToken(command = command)
        val otherToken = tokenCommandService.issueToken(command = command)

        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = logoutToken.refreshToken)

        val otherUser = tokenQueryService.findLoginUserByAccessToken(accessToken = otherToken.accessToken)
        assertEquals(USER_SEQ, otherUser.userSeq)
    }

    @Test
    @DisplayName(value = "리프레시 토큰으로 로그아웃하면 사용자 로그인 세션 목록에서도 해당 세션이 삭제된다.")
    fun logoutUserLoginSessionListDeletionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val logoutToken = tokenCommandService.issueToken(command = command)
        val otherToken = tokenCommandService.issueToken(command = command)
        val otherUser = tokenQueryService.findLoginUserByAccessToken(accessToken = otherToken.accessToken)

        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = logoutToken.refreshToken)

        assertEquals(setOf(otherUser.sessionId), findUserLoginSessionIds(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "리프레시 토큰 대신 액세스 토큰으로 로그아웃하면 로그인 세션은 유지된다.")
    fun accessTokenLogoutSessionKeepTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = token.accessToken)

        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        assertEquals(USER_SEQ, loginUser.userSeq)
    }

    @Test
    @DisplayName(value = "리프레시 토큰 없이 로그아웃해도 예외가 발생하지 않는다.")
    fun missingRefreshTokenLogoutTest() {
        assertDoesNotThrow {
            tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = null)
        }
    }

    @Test
    @DisplayName(value = "리프레시 토큰으로 재발급하면 같은 로그인 세션의 새 토큰을 응답한다.")
    fun tokenReissueTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)

        val reissuedToken = tokenCommandService.reissueToken(refreshToken = token.refreshToken)

        val reissuedLoginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = reissuedToken.accessToken)
        assertAll(
            { assertNotEquals(token.refreshToken, reissuedToken.refreshToken) },
            { assertEquals(loginUser.userSeq, reissuedLoginUser.userSeq) },
            { assertEquals(loginUser.sessionId, reissuedLoginUser.sessionId) }
        )
    }

    @Test
    @DisplayName(value = "재발급하면 로그인 세션 만료 시간이 다시 연장된다.")
    fun loginSessionExpirationExtensionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        updateLoginSessionExpiration(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId,
            expiration = Duration.ofSeconds(SHORT_EXPIRATION_SECONDS)
        )

        tokenCommandService.reissueToken(refreshToken = token.refreshToken)

        val expiration = findLoginSessionExpiration(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId
        )
        assertTrue(SHORT_EXPIRATION_SECONDS < expiration)
    }

    @Test
    @DisplayName(value = "직전 리프레시 토큰으로 10초 안에 다시 재발급하면 현재 리프레시 토큰을 응답한다.")
    fun previousRefreshTokenGraceReissueTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val reissuedToken = tokenCommandService.reissueToken(refreshToken = token.refreshToken)

        val graceReissuedToken = tokenCommandService.reissueToken(refreshToken = token.refreshToken)

        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = graceReissuedToken.accessToken)
        assertAll(
            { assertEquals(reissuedToken.refreshToken, graceReissuedToken.refreshToken) },
            { assertEquals(USER_SEQ, loginUser.userSeq) }
        )
    }

    @Test
    @DisplayName(value = "유예 시간이 지난 직전 리프레시 토큰으로 재발급하면 LoginRequiredException이 발생하고 로그인 세션이 삭제된다.")
    fun expiredPreviousRefreshTokenRejectionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val reissuedToken = tokenCommandService.reissueToken(refreshToken = token.refreshToken)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = reissuedToken.accessToken)
        expirePreviousRefreshToken(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId
        )

        val exception = assertThrows<UserTypeException> {
            tokenCommandService.reissueToken(refreshToken = token.refreshToken)
        }

        val sessionException = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = reissuedToken.accessToken)
        }
        assertAll(
            { assertEquals(LOGIN_REQUIRED, exception.codeAndMessage) },
            { assertEquals(LOGIN_REQUIRED, sessionException.codeAndMessage) }
        )
    }

    @Test
    @DisplayName(value = "두 번 전에 사용한 리프레시 토큰으로 재발급하면 LoginRequiredException이 발생한다.")
    fun olderRefreshTokenRejectionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val reissuedToken = tokenCommandService.reissueToken(refreshToken = token.refreshToken)
        tokenCommandService.reissueToken(refreshToken = reissuedToken.refreshToken)

        val exception = assertThrows<UserTypeException> {
            tokenCommandService.reissueToken(refreshToken = token.refreshToken)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "리프레시 토큰이 없으면 LoginRequiredException이 발생한다.")
    fun missingRefreshTokenRejectionTest() {
        val exception = assertThrows<UserTypeException> {
            tokenCommandService.reissueToken(refreshToken = null)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "액세스 토큰으로 재발급하면 LoginRequiredException이 발생한다.")
    fun accessTokenReissueRejectionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        val exception = assertThrows<UserTypeException> {
            tokenCommandService.reissueToken(refreshToken = token.accessToken)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "로그아웃한 로그인 세션의 리프레시 토큰으로 재발급하면 LoginRequiredException이 발생한다.")
    fun loggedOutRefreshTokenRejectionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = token.refreshToken)

        val exception = assertThrows<UserTypeException> {
            tokenCommandService.reissueToken(refreshToken = token.refreshToken)
        }

        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 로그인 세션에 약관 동의 버전을 기록해도 로그인 세션이 다시 생성되지 않는다.")
    fun deletedLoginSessionAgreedTermsVersionsUpdateTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = token.refreshToken)

        tokenCommandService.updateAgreedTermsVersions(
            tlUser = loginUser,
            agreedTermsVersions = TermsCode.findCurrentVersions()
        )

        assertEquals(
            NO_KEY_EXPIRATION,
            findLoginSessionExpiration(
                userSeq = loginUser.userSeq,
                sessionId = loginUser.sessionId
            )
        )
    }
}
