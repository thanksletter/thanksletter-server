package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.test.user.documentationtest.snippet.UserCommandSnippet.createWithdrawalHandler
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 회원 탈퇴 문서화 테스트")
internal class UserCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val WITHDRAWAL_PATH = "/api/users/me"
    }

    @Autowired
    private lateinit var userWithdrawalFacade: UserWithdrawalFacade

    @Test
    @DisplayName(value = "회원 탈퇴에 성공하면 204 응답과 만료된 토큰 쿠키를 받는다.")
    fun withdrawalNoContentDocumentationTest() {
        every { userWithdrawalFacade.withdrawUser(tlUser = any()) } just runs

        mockMvc.perform(delete(WITHDRAWAL_PATH))
            .andExpect(status().isNoContent)
            .andExpect(cookie().path(ACCESS_TOKEN_COOKIE_NAME, "/api"))
            .andExpect(cookie().maxAge(ACCESS_TOKEN_COOKIE_NAME, 0))
            .andExpect(cookie().path(REFRESH_TOKEN_COOKIE_NAME, "/api/auth"))
            .andExpect(cookie().maxAge(REFRESH_TOKEN_COOKIE_NAME, 0))
            .andDo(createWithdrawalHandler(identifier = IDENTIFIER))

        verify(exactly = 1) { userWithdrawalFacade.withdrawUser(tlUser = any()) }
    }
}
