package com.thanksletter.app.common.web

import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.facade.LoginUserFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.modules.api.log.RequestLogAttributes.recordUserSeq
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import jakarta.servlet.http.HttpServletRequest
import org.springframework.core.MethodParameter
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer
import org.springframework.web.util.WebUtils

class LoginUserArgumentBinder(
    private val tokenQueryUseCase: TokenQueryUseCase,
    private val loginUserFacade: LoginUserFacade
) : HandlerMethodArgumentResolver {

    override fun supportsParameter(parameter: MethodParameter): Boolean {
        return parameter.hasParameterAnnotation(LoginOnly::class.java)
                && parameter.parameterType == ThanksLetterUser::class.java
    }

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?
    ): ThanksLetterUser {
        val request = webRequest.getNativeRequest(HttpServletRequest::class.java)
        val accessToken = request?.let { WebUtils.getCookie(it, ACCESS_TOKEN_COOKIE_NAME) }?.value
        val tlUser = findLoginUser(
            parameter = parameter,
            accessToken = accessToken
        )
        recordUserSeq(userSeq = tlUser.userSeq)
        return tlUser
    }

    private fun findLoginUser(
        parameter: MethodParameter,
        accessToken: String?
    ): ThanksLetterUser {
        val termsAgreementRequired = parameter.getParameterAnnotation(LoginOnly::class.java)?.termsAgreementRequired != false
        if (!termsAgreementRequired) {
            return tokenQueryUseCase.findLoginUserByAccessToken(accessToken = accessToken)
        }
        return loginUserFacade.findTermsAgreedUserByAccessToken(accessToken = accessToken)
    }
}
