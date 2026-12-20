package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.facade.UserTermsAgreementFacade
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredRefreshTokenCookie
import com.thanksletter.app.core.user.presentation.request.UserTermsAgreementCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/users"])
class UserCommandApi(
    private val userWithdrawalFacade: UserWithdrawalFacade,
    private val userTermsAgreementFacade: UserTermsAgreementFacade,
    private val validator: UserClientValidator
) {

    @PostMapping(path = ["/me/terms-agreements"])
    fun agreeTerms(
        @LoginOnly(termsAgreementRequired = false) thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserTermsAgreementCreateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateUserTermsAgreementCreateRequest(request = request)
        userTermsAgreementFacade.agreeTerms(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/me/signup"])
    fun cancelSignUp(
        @LoginOnly(termsAgreementRequired = false) thanksLetterUser: ThanksLetterUser,
        response: HttpServletResponse
    ): ApiResponse<Unit> {
        userTermsAgreementFacade.cancelSignUp(tlUser = thanksLetterUser)
        addExpiredTokenCookies(response = response)
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/me"])
    fun withdrawUser(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        response: HttpServletResponse
    ): ApiResponse<Unit> {
        userWithdrawalFacade.withdrawUser(tlUser = thanksLetterUser)
        addExpiredTokenCookies(response = response)
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    private fun addExpiredTokenCookies(response: HttpServletResponse) {
        response.addHeader(
            SET_COOKIE,
            createExpiredAccessTokenCookie().toString()
        )
        response.addHeader(
            SET_COOKIE,
            createExpiredRefreshTokenCookie().toString()
        )
    }
}
