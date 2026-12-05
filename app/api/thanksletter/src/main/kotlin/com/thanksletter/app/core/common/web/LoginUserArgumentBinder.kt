package com.thanksletter.app.core.common.web

import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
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
    private val tokenQueryUseCase: TokenQueryUseCase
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
        return tokenQueryUseCase.findLoginUserByAccessToken(accessToken = accessToken)
    }
}
