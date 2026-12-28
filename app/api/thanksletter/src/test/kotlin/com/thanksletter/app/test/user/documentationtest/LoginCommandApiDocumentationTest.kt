package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.AuthorizationDto
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createAuthorizationUrlHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createGoogleAuthorizationUrlHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createLogoutHandler
import com.thanksletter.modules.auth.social.SocialProvider.GOOGLE
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import jakarta.servlet.http.Cookie
import java.time.Duration
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 로그인 주소 발급, 로그아웃 문서화 테스트")
internal class LoginCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val AUTHORIZATION_URL_PATH = "/api/auth/login"
        private const val GOOGLE_AUTHORIZATION_URL_PATH = "/api/auth/login/google"
        private const val LOGOUT_PATH = "/api/auth/logout"
        private const val PREVIOUS_STATE = "2a9d4c7b-8e1f-4b3a-a6c5-9f0e1d2c3b4a"
        private const val STATE = "7f1c2b9e-4d3a-4f6e-9b8a-1c2d3e4f5a6b"
        private const val REFRESH_TOKEN = "refresh-token"
        private val AUTHORIZATION = AuthorizationDto(
            authorizationUrl = "https://kauth.kakao.com/oauth/authorize?response_type=code&client_id=client-id&redirect_uri=https%3A%2F%2Fthanksletter.com%2Fapi%2Fauth%2Flogin%2Fcallback&state=$STATE",
            state = STATE,
            stateExpiration = Duration.ofMinutes(5)
        )
        private val GOOGLE_AUTHORIZATION = AuthorizationDto(
            authorizationUrl = "https://accounts.google.com/o/oauth2/v2/auth?response_type=code&client_id=client-id&redirect_uri=https%3A%2F%2Fthanksletter.com%2Fapi%2Fauth%2Flogin%2Fgoogle%2Fcallback&scope=openid%20profile&state=$STATE",
            state = STATE,
            stateExpiration = Duration.ofMinutes(5)
        )
    }

    @Autowired
    private lateinit var loginFacade: LoginFacade

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Test
    @DisplayName(value = "카카오 로그인 주소 발급에 성공하면 200 응답과 상태 값 쿠키를 받는다.")
    fun authorizationUrlOkDocumentationTest() {
        every {
            loginFacade.createAuthorization(
                provider = KAKAO,
                previousState = PREVIOUS_STATE
            )
        } returns AUTHORIZATION

        mockMvc.perform(
            get(AUTHORIZATION_URL_PATH)
                .cookie(Cookie(LOGIN_STATE_COOKIE_NAME, PREVIOUS_STATE))
        )
            .andExpect(status().isOk)
            .andExpect(cookie().value(LOGIN_STATE_COOKIE_NAME, STATE))
            .andExpect(cookie().httpOnly(LOGIN_STATE_COOKIE_NAME, true))
            .andDo(createAuthorizationUrlHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "구글 로그인 주소 발급에 성공하면 200 응답과 상태 값 쿠키를 받는다.")
    fun googleAuthorizationUrlOkDocumentationTest() {
        every {
            loginFacade.createAuthorization(
                provider = GOOGLE,
                previousState = PREVIOUS_STATE
            )
        } returns GOOGLE_AUTHORIZATION

        mockMvc.perform(
            get(GOOGLE_AUTHORIZATION_URL_PATH)
                .cookie(Cookie(LOGIN_STATE_COOKIE_NAME, PREVIOUS_STATE))
        )
            .andExpect(status().isOk)
            .andExpect(cookie().value(LOGIN_STATE_COOKIE_NAME, STATE))
            .andExpect(cookie().httpOnly(LOGIN_STATE_COOKIE_NAME, true))
            .andDo(createGoogleAuthorizationUrlHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "리프레시 토큰 쿠키로 로그아웃하면 204 응답과 만료된 토큰 쿠키를 받는다.")
    fun logoutNoContentDocumentationTest() {
        every { tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = REFRESH_TOKEN) } just runs

        mockMvc.perform(
            post(LOGOUT_PATH)
                .cookie(Cookie(REFRESH_TOKEN_COOKIE_NAME, REFRESH_TOKEN))
        )
            .andExpect(status().isNoContent)
            .andExpect(cookie().path(ACCESS_TOKEN_COOKIE_NAME, "/api"))
            .andExpect(cookie().maxAge(ACCESS_TOKEN_COOKIE_NAME, 0))
            .andExpect(cookie().path(REFRESH_TOKEN_COOKIE_NAME, "/api/auth"))
            .andExpect(cookie().maxAge(REFRESH_TOKEN_COOKIE_NAME, 0))
            .andDo(createLogoutHandler(identifier = IDENTIFIER))

        verify(exactly = 1) { tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = REFRESH_TOKEN) }
    }

    @Test
    @DisplayName(value = "토큰 쿠키 없이 로그아웃해도 204 응답과 만료된 토큰 쿠키를 받는다.")
    fun logoutWithoutTokenNoContentDocumentationTest() {
        every { tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = null) } just runs

        mockMvc.perform(post(LOGOUT_PATH))
            .andExpect(status().isNoContent)
            .andExpect(cookie().maxAge(ACCESS_TOKEN_COOKIE_NAME, 0))
            .andExpect(cookie().maxAge(REFRESH_TOKEN_COOKIE_NAME, 0))
            .andDo(createLogoutHandler(identifier = IDENTIFIER))

        verify(exactly = 1) { tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = null) }
    }
}
