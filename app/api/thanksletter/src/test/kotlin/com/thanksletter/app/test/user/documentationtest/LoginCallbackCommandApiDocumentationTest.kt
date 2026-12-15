package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.common.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS
import com.thanksletter.app.core.user.application.dto.AuthorizationDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.UNDER_14_USER
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.facade.LoginFacade.Companion.NICKNAME_CONSENT_STATE_PREFIX
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.KAKAO_ACCESS_DENIED_ERROR
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.KAKAO_ERROR_PARAMETER_NAME
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.KAKAO_LOGIN_CANCELED_ERROR_DESCRIPTION
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.KAKAO_UNDER_14_ERROR_DESCRIPTION
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.LOGIN_ERROR_PARAMETER_NAME
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.LOGIN_REDIRECT_PATH
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCallbackCommandSnippet.createLoginCancelHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCallbackCommandSnippet.createLoginFailureHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCallbackCommandSnippet.createLoginSuccessHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCallbackCommandSnippet.createNicknameConsentHandler
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.modules.lock.exception.LockTypeException
import io.mockk.every
import io.mockk.verify
import jakarta.servlet.http.Cookie
import java.time.Duration
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 카카오 로그인 문서화 테스트")
internal class LoginCallbackCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val LOGIN_PATH = "/api/auth/login/callback"
        private const val CODE = "kakao-authorization-code"
        private const val STATE = "7f1c2b9e-4d3a-4f6e-9b8a-1c2d3e4f5a6b"
        private const val NICKNAME_CONSENT_STATE = "$NICKNAME_CONSENT_STATE_PREFIX$STATE"
        private const val NICKNAME_CONSENT_URL = "https://kauth.kakao.com/oauth/authorize?scope=profile_nickname&state=$NICKNAME_CONSENT_STATE"
        private val TOKEN = ThanksLetterToken(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            accessTokenExpiresInSeconds = 1_800,
            refreshTokenExpiresInSeconds = 1_209_600
        )
    }

    @Autowired
    private lateinit var loginFacade: LoginFacade

    @Test
    @DisplayName(value = "카카오 로그인에 성공하면 토큰 쿠키를 받고 첫 화면으로 이동한다.")
    fun loginRedirectDocumentationTest() {
        every { loginFacade.login(command = any()) } returns TOKEN

        performLogin(state = STATE)
            .andExpect(status().isFound)
            .andExpect(redirectedUrl(LOGIN_REDIRECT_PATH))
            .andExpect(cookie().value(ACCESS_TOKEN_COOKIE_NAME, TOKEN.accessToken))
            .andExpect(cookie().httpOnly(ACCESS_TOKEN_COOKIE_NAME, true))
            .andExpect(cookie().path(ACCESS_TOKEN_COOKIE_NAME, "/api"))
            .andExpect(cookie().maxAge(ACCESS_TOKEN_COOKIE_NAME, TOKEN.accessTokenExpiresInSeconds))
            .andExpect(cookie().value(REFRESH_TOKEN_COOKIE_NAME, TOKEN.refreshToken))
            .andExpect(cookie().httpOnly(REFRESH_TOKEN_COOKIE_NAME, true))
            .andExpect(cookie().path(REFRESH_TOKEN_COOKIE_NAME, "/api/auth"))
            .andExpect(cookie().maxAge(REFRESH_TOKEN_COOKIE_NAME, TOKEN.refreshTokenExpiresInSeconds))
            .andExpect(cookie().maxAge(LOGIN_STATE_COOKIE_NAME, 0))
            .andDo(createLoginSuccessHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "카카오 동의 화면에서 로그인을 취소하면 오류 코드 없이 첫 화면으로 이동한다.")
    fun loginCancelRedirectDocumentationTest() {
        performKakaoAccessDenied(errorDescription = KAKAO_LOGIN_CANCELED_ERROR_DESCRIPTION)
            .andExpect(status().isFound)
            .andExpect(redirectedUrl(LOGIN_REDIRECT_PATH))
            .andExpect(cookie().maxAge(LOGIN_STATE_COOKIE_NAME, 0))
            .andDo(createLoginCancelHandler(identifier = IDENTIFIER))

        verify(exactly = 0) { loginFacade.login(command = any()) }
    }

    @Test
    @DisplayName(value = "상태 값이 올바르지 않으면 오류 코드를 담아 첫 화면으로 이동한다.")
    fun invalidStateLoginRedirectDocumentationTest() {
        documentLoginFailure(codeAndMessage = INVALID_LOGIN_STATE)
    }

    @Test
    @DisplayName(value = "카카오가 인가 코드를 거절하면 오류 코드를 담아 첫 화면으로 이동한다.")
    fun invalidCodeLoginRedirectDocumentationTest() {
        documentLoginFailure(codeAndMessage = INVALID_SOCIAL_LOGIN_CODE)
    }

    @Test
    @DisplayName(value = "카카오 닉네임을 제공받지 못하면 닉네임 추가 동의 화면으로 이동한다.")
    fun noNicknameLoginConsentRedirectDocumentationTest() {
        every { loginFacade.login(command = any()) } throws UserTypeException.from(codeAndMessage = SOCIAL_NICKNAME_REQUIRED)
        every { loginFacade.createNicknameConsentAuthorization() } returns AuthorizationDto(
            authorizationUrl = NICKNAME_CONSENT_URL,
            state = NICKNAME_CONSENT_STATE,
            stateExpiration = Duration.ofMinutes(5)
        )

        performLogin(state = STATE)
            .andExpect(status().isFound)
            .andExpect(redirectedUrl(NICKNAME_CONSENT_URL))
            .andExpect(cookie().value(LOGIN_STATE_COOKIE_NAME, NICKNAME_CONSENT_STATE))
            .andDo(createNicknameConsentHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "추가 동의 후에도 카카오 닉네임을 제공받지 못하면 오류 코드를 담아 첫 화면으로 이동한다.")
    fun noNicknameAfterConsentLoginRedirectDocumentationTest() {
        every { loginFacade.login(command = any()) } throws UserTypeException.from(codeAndMessage = SOCIAL_NICKNAME_REQUIRED)

        performLogin(state = NICKNAME_CONSENT_STATE)
            .andExpect(status().isFound)
            .andExpect(redirectedUrl(createFailureRedirectUrl(codeAndMessage = SOCIAL_NICKNAME_REQUIRED)))
            .andDo(createLoginFailureHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "카카오가 만 14세 미만 사용자의 로그인을 거절하면 오류 코드를 담아 첫 화면으로 이동한다.")
    fun under14UserLoginRedirectDocumentationTest() {
        performKakaoAccessDenied(errorDescription = KAKAO_UNDER_14_ERROR_DESCRIPTION)
            .andExpect(status().isFound)
            .andExpect(redirectedUrl(createFailureRedirectUrl(codeAndMessage = UNDER_14_USER)))
            .andDo(createLoginFailureHandler(identifier = IDENTIFIER))

        verify(exactly = 0) { loginFacade.login(command = any()) }
    }

    @Test
    @DisplayName(value = "카카오 로그인에 장애가 있으면 오류 코드를 담아 첫 화면으로 이동한다.")
    fun kakaoUnavailableLoginRedirectDocumentationTest() {
        documentLoginFailure(codeAndMessage = SOCIAL_LOGIN_UNAVAILABLE)
    }

    @Test
    @DisplayName(value = "같은 계정의 가입을 처리하고 있으면 오류 코드를 담아 첫 화면으로 이동한다.")
    fun requestInProgressLoginRedirectDocumentationTest() {
        every { loginFacade.login(command = any()) } throws LockTypeException(
            message = "같은 요청의 처리 대기 시간이 초과되었습니다.",
            cause = null
        )

        performLogin(state = STATE)
            .andExpect(status().isFound)
            .andExpect(redirectedUrl(createFailureRedirectUrl(codeAndMessage = REQUEST_IN_PROGRESS)))
            .andDo(createLoginFailureHandler(identifier = IDENTIFIER))
    }

    private fun documentLoginFailure(codeAndMessage: UserCodeAndMessage) {
        every { loginFacade.login(command = any()) } throws UserTypeException.from(codeAndMessage = codeAndMessage)

        performLogin(state = STATE)
            .andExpect(status().isFound)
            .andExpect(redirectedUrl(createFailureRedirectUrl(codeAndMessage = codeAndMessage)))
            .andDo(createLoginFailureHandler(identifier = IDENTIFIER))
    }

    private fun performLogin(state: String): ResultActions {
        return mockMvc.perform(
            get(LOGIN_PATH)
                .param("code", CODE)
                .param("state", state)
                .cookie(Cookie(LOGIN_STATE_COOKIE_NAME, state))
        )
    }

    private fun performKakaoAccessDenied(errorDescription: String): ResultActions {
        return mockMvc.perform(
            get(LOGIN_PATH)
                .param(KAKAO_ERROR_PARAMETER_NAME, KAKAO_ACCESS_DENIED_ERROR)
                .param(KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME, errorDescription)
                .param("state", STATE)
                .cookie(Cookie(LOGIN_STATE_COOKIE_NAME, STATE))
        )
    }

    private fun createFailureRedirectUrl(codeAndMessage: CodeAndMessage): String {
        return "$LOGIN_REDIRECT_PATH?$LOGIN_ERROR_PARAMETER_NAME=${codeAndMessage.name}"
    }
}
