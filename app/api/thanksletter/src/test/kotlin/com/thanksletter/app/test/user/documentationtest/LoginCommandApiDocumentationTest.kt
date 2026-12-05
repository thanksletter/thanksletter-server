package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.dto.AuthorizationDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createAuthorizationUrlHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createLogoutHandler
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createReissueHandler
import com.thanksletter.modules.auth.token.ThanksLetterToken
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

@DisplayName(value = "[DocumentationTest] 카카오 로그인 주소 발급, 로그아웃, 토큰 재발급 문서화 테스트")
internal class LoginCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val AUTHORIZATION_URL_PATH = "/api/auth/login"
        private const val LOGOUT_PATH = "/api/auth/logout"
        private const val REISSUE_PATH = "/api/auth/refresh"
        private const val STATE = "7f1c2b9e-4d3a-4f6e-9b8a-1c2d3e4f5a6b"
        private const val REFRESH_TOKEN = "refresh-token"
        private val AUTHORIZATION = AuthorizationDto(
            authorizationUrl = "https://kauth.kakao.com/oauth/authorize?response_type=code&client_id=client-id&redirect_uri=https%3A%2F%2Fthanksletter.com%2Fapi%2Fauth%2Flogin%2Fcallback&state=$STATE",
            state = STATE,
            stateExpiration = Duration.ofMinutes(5)
        )
        private val TOKEN = ThanksLetterToken(
            accessToken = "new-access-token",
            refreshToken = "new-refresh-token",
            accessTokenExpiresInSeconds = 1_800,
            refreshTokenExpiresInSeconds = 1_209_600
        )
    }

    @Autowired
    private lateinit var loginFacade: LoginFacade

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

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
    @DisplayName(value = "로그인 토큰 재발급에 성공하면 204 응답과 새 토큰 쿠키를 받는다.")
    fun reissueNoContentDocumentationTest() {
        every { tokenCommandService.reissueToken(refreshToken = any()) } returns TOKEN

        mockMvc.perform(
            post(REISSUE_PATH)
                .cookie(Cookie(REFRESH_TOKEN_COOKIE_NAME, "refresh-token"))
        )
            .andExpect(status().isNoContent)
            .andExpect(cookie().value(ACCESS_TOKEN_COOKIE_NAME, TOKEN.accessToken))
            .andExpect(cookie().value(REFRESH_TOKEN_COOKIE_NAME, TOKEN.refreshToken))
            .andDo(createReissueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "리프레시 토큰을 확인하지 못하면 401 응답을 받는다.")
    fun reissueUnauthorizedDocumentationTest() {
        every { tokenCommandService.reissueToken(refreshToken = any()) } throws UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)

        mockMvc.perform(
            post(REISSUE_PATH)
                .cookie(Cookie(REFRESH_TOKEN_COOKIE_NAME, "used-refresh-token"))
        )
            .andExpect(status().isUnauthorized)
            .andDo(createReissueHandler(identifier = IDENTIFIER))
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
