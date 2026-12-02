package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.application.dto.AuthorizationDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.WITHDRAWN_USER
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCommandApi.Companion.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createAuthorizationUrlHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createLoginHandler
import com.thanksletter.modules.auth.token.ThanksLetterToken
import io.mockk.every
import jakarta.servlet.http.Cookie
import java.time.Duration
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 카카오 로그인 문서화 테스트")
internal class LoginCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val AUTHORIZATION_URL_PATH = "/api/auth/login"
        private const val LOGIN_PATH = "/api/auth/login/callback"
        private const val CODE = "kakao-authorization-code"
        private const val STATE = "7f1c2b9e-4d3a-4f6e-9b8a-1c2d3e4f5a6b"
        private val AUTHORIZATION = AuthorizationDto(
            authorizationUrl = "https://kauth.kakao.com/oauth/authorize?response_type=code&client_id=client-id&redirect_uri=https%3A%2F%2Fapi.thanksletter.com%2Fapi%2Fauth%2Flogin%2Fcallback&state=$STATE",
            state = STATE,
            stateExpiration = Duration.ofMinutes(5)
        )
        private val TOKEN = ThanksLetterToken(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            accessTokenExpiresInSeconds = 600,
            refreshTokenExpiresInSeconds = 1_209_600
        )
    }

    @Autowired
    private lateinit var loginFacade: LoginFacade

    @Test
    @DisplayName(value = "카카오 로그인 주소 발급에 성공하면 200 응답과 상태 값 쿠키를 받는다.")
    fun authorizationUrlOkDocumentationTest() {
        every { loginFacade.createAuthorization() } returns AUTHORIZATION

        mockMvc.perform(get(AUTHORIZATION_URL_PATH))
            .andExpect(status().isOk)
            .andExpect(cookie().value(LOGIN_STATE_COOKIE_NAME, STATE))
            .andExpect(cookie().httpOnly(LOGIN_STATE_COOKIE_NAME, true))
            .andDo(createAuthorizationUrlHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "카카오 로그인에 성공하면 200 응답과 토큰을 받는다.")
    fun loginOkDocumentationTest() {
        every { loginFacade.login(command = any()) } returns TOKEN

        performLogin()
            .andExpect(status().isOk)
            .andExpect(cookie().maxAge(LOGIN_STATE_COOKIE_NAME, 0))
            .andDo(createLoginHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "상태 값이 올바르지 않으면 400 응답을 받는다.")
    fun invalidStateLoginBadRequestDocumentationTest() {
        documentLoginFailure(codeAndMessage = INVALID_LOGIN_STATE)
    }

    @Test
    @DisplayName(value = "카카오가 인가 코드를 거절하면 400 응답을 받는다.")
    fun invalidCodeLoginBadRequestDocumentationTest() {
        documentLoginFailure(codeAndMessage = INVALID_SOCIAL_LOGIN_CODE)
    }

    @Test
    @DisplayName(value = "카카오 닉네임을 제공받지 못하면 400 응답을 받는다.")
    fun noNicknameLoginBadRequestDocumentationTest() {
        documentLoginFailure(codeAndMessage = SOCIAL_NICKNAME_REQUIRED)
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 로그인하면 403 응답을 받는다.")
    fun withdrawnUserLoginForbiddenDocumentationTest() {
        documentLoginFailure(codeAndMessage = WITHDRAWN_USER)
    }

    @Test
    @DisplayName(value = "카카오 로그인에 장애가 있으면 502 응답을 받는다.")
    fun kakaoUnavailableLoginBadGatewayDocumentationTest() {
        documentLoginFailure(codeAndMessage = SOCIAL_LOGIN_UNAVAILABLE)
    }

    private fun documentLoginFailure(codeAndMessage: UserCodeAndMessage) {
        every { loginFacade.login(command = any()) } throws UserTypeException.from(codeAndMessage = codeAndMessage)

        performLogin()
            .andExpect(status().`is`(codeAndMessage.code))
            .andDo(createLoginHandler(identifier = IDENTIFIER))
    }

    private fun performLogin(): ResultActions {
        return mockMvc.perform(
            get(LOGIN_PATH)
                .param("code", CODE)
                .param("state", STATE)
                .cookie(Cookie(LOGIN_STATE_COOKIE_NAME, STATE))
        )
    }
}
