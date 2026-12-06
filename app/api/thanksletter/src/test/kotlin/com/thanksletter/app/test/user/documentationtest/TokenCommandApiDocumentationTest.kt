package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.test.user.documentationtest.snippet.TokenCommandSnippet.createReissueHandler
import com.thanksletter.modules.auth.token.ThanksLetterToken
import io.mockk.every
import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 로그인 토큰 재발급 문서화 테스트")
internal class TokenCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val REISSUE_PATH = "/api/auth/refresh"
        private const val REFRESH_TOKEN = "refresh-token"
        private val TOKEN = ThanksLetterToken(
            accessToken = "new-access-token",
            refreshToken = "new-refresh-token",
            accessTokenExpiresInSeconds = 1_800,
            refreshTokenExpiresInSeconds = 1_209_600
        )
    }

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Test
    @DisplayName(value = "로그인 토큰 재발급에 성공하면 204 응답과 새 토큰 쿠키를 받는다.")
    fun reissueNoContentDocumentationTest() {
        every { tokenCommandService.reissueToken(refreshToken = REFRESH_TOKEN) } returns TOKEN

        mockMvc.perform(
            post(REISSUE_PATH)
                .cookie(Cookie(REFRESH_TOKEN_COOKIE_NAME, REFRESH_TOKEN))
        )
            .andExpect(status().isNoContent)
            .andExpect(cookie().value(ACCESS_TOKEN_COOKIE_NAME, TOKEN.accessToken))
            .andExpect(cookie().value(REFRESH_TOKEN_COOKIE_NAME, TOKEN.refreshToken))
            .andDo(createReissueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "리프레시 토큰으로 재발급하지 못하면 401 응답과 만료된 토큰 쿠키를 받는다.")
    fun reissueUnauthorizedDocumentationTest() {
        every { tokenCommandService.reissueToken(refreshToken = REFRESH_TOKEN) } throws UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)

        mockMvc.perform(
            post(REISSUE_PATH)
                .cookie(Cookie(REFRESH_TOKEN_COOKIE_NAME, REFRESH_TOKEN))
        )
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.code").value(LOGIN_REQUIRED.code))
            .andExpect(jsonPath("$.message").value(LOGIN_REQUIRED.message))
            .andExpect(cookie().path(ACCESS_TOKEN_COOKIE_NAME, "/api"))
            .andExpect(cookie().maxAge(ACCESS_TOKEN_COOKIE_NAME, 0))
            .andExpect(cookie().path(REFRESH_TOKEN_COOKIE_NAME, "/api/auth"))
            .andExpect(cookie().maxAge(REFRESH_TOKEN_COOKIE_NAME, 0))
            .andDo(createReissueHandler(identifier = IDENTIFIER))
    }
}
