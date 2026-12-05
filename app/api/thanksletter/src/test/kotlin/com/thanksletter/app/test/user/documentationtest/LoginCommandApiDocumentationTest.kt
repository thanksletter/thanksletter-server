package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.application.dto.AuthorizationDto
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.test.user.documentationtest.snippet.LoginCommandSnippet.createAuthorizationUrlHandler
import io.mockk.every
import java.time.Duration
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 카카오 로그인 주소 발급 문서화 테스트")
internal class LoginCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val AUTHORIZATION_URL_PATH = "/api/auth/login"
        private const val STATE = "7f1c2b9e-4d3a-4f6e-9b8a-1c2d3e4f5a6b"
        private val AUTHORIZATION = AuthorizationDto(
            authorizationUrl = "https://kauth.kakao.com/oauth/authorize?response_type=code&client_id=client-id&redirect_uri=https%3A%2F%2Fthanksletter.com%2Fapi%2Fauth%2Flogin%2Fcallback&state=$STATE",
            state = STATE,
            stateExpiration = Duration.ofMinutes(5)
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
}
