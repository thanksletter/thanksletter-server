package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 로그인 세션 통합 테스트")
internal class TokenCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
    }

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @Test
    @DisplayName(value = "로그아웃하면 같은 액세스 토큰으로 로그인 사용자를 확인할 수 없다.")
    fun logoutLoginSessionDeletionTest() {
        val token = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)

        tokenCommandService.deleteLoginSession(tlUser = loginUser)

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }
        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "로그아웃해도 같은 사용자의 다른 로그인 세션은 유지된다.")
    fun otherLoginSessionKeepTest() {
        val logoutToken = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))
        val otherToken = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))
        val logoutUser = tokenQueryService.findLoginUserByAccessToken(accessToken = logoutToken.accessToken)

        tokenCommandService.deleteLoginSession(tlUser = logoutUser)

        val otherUser = tokenQueryService.findLoginUserByAccessToken(accessToken = otherToken.accessToken)
        assertEquals(USER_SEQ, otherUser.userSeq)
    }
}
