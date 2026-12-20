package com.thanksletter.app.test.user.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_AGREED_TERMS_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.UserTermsAgreementFacade
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.request.UserTermsAgreementCreateRequest
import com.thanksletter.app.test.user.documentationtest.snippet.UserCommandSnippet.createSignUpCancelHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserCommandSnippet.createTermsAgreementHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserCommandSnippet.createWithdrawalHandler
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 약관 동의, 가입 취소, 회원 탈퇴 문서화 테스트")
internal class UserCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val TERMS_AGREEMENT_PATH = "/api/users/me/terms-agreements"
        private const val SIGN_UP_CANCEL_PATH = "/api/users/me/signup"
        private const val WITHDRAWAL_PATH = "/api/users/me"
        private val TERMS_AGREEMENT_REQUEST = UserTermsAgreementCreateRequest(termsCodes = listOf(SERVICE.name, PRIVACY.name))
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var userTermsAgreementFacade: UserTermsAgreementFacade

    @Autowired
    private lateinit var userWithdrawalFacade: UserWithdrawalFacade

    @Test
    @DisplayName(value = "약관 동의에 성공하면 204 응답을 받는다.")
    fun termsAgreementNoContentDocumentationTest() {
        every {
            userTermsAgreementFacade.agreeTerms(
                tlUser = any(),
                command = any()
            )
        } just runs

        mockMvc.perform(
            post(TERMS_AGREEMENT_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(TERMS_AGREEMENT_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createTermsAgreementHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 약관에 동의하면 404 응답을 받는다.")
    fun termsAgreementNotFoundDocumentationTest() {
        every {
            userTermsAgreementFacade.agreeTerms(
                tlUser = any(),
                command = any()
            )
        } throws UserTypeException.from(codeAndMessage = USER_NOT_FOUND)

        mockMvc.perform(
            post(TERMS_AGREEMENT_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(TERMS_AGREEMENT_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createTermsAgreementHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "가입 취소에 성공하면 204 응답과 만료된 토큰 쿠키를 받는다.")
    fun signUpCancelNoContentDocumentationTest() {
        every { userTermsAgreementFacade.cancelSignUp(tlUser = any()) } just runs

        mockMvc.perform(delete(SIGN_UP_CANCEL_PATH))
            .andExpect(status().isNoContent)
            .andExpect(cookie().path(ACCESS_TOKEN_COOKIE_NAME, "/api"))
            .andExpect(cookie().maxAge(ACCESS_TOKEN_COOKIE_NAME, 0))
            .andExpect(cookie().path(REFRESH_TOKEN_COOKIE_NAME, "/api/auth"))
            .andExpect(cookie().maxAge(REFRESH_TOKEN_COOKIE_NAME, 0))
            .andDo(createSignUpCancelHandler(identifier = IDENTIFIER))

        verify(exactly = 1) { userTermsAgreementFacade.cancelSignUp(tlUser = any()) }
    }

    @Test
    @DisplayName(value = "약관에 동의한 사용자가 가입 취소를 요청하면 409 응답을 받는다.")
    fun signUpCancelConflictDocumentationTest() {
        every { userTermsAgreementFacade.cancelSignUp(tlUser = any()) } throws UserTypeException.from(codeAndMessage = ALREADY_AGREED_TERMS_USER)

        mockMvc.perform(delete(SIGN_UP_CANCEL_PATH))
            .andExpect(status().isConflict)
            .andDo(createSignUpCancelHandler(identifier = IDENTIFIER))
    }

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
