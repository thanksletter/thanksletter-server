package com.thanksletter.app.core.common.web

import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.core.MethodParameter
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer

class LoginUserArgumentBinder : HandlerMethodArgumentResolver {

    companion object {
        const val FIXED_LOGIN_USER_SEQ = 1L
        private const val FIXED_LOGIN_SESSION_ID = "fixed-login-session"
    }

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
        val thanksLetterUser = ThanksLetterUser.of(
            userSeq = FIXED_LOGIN_USER_SEQ,
            sessionId = FIXED_LOGIN_SESSION_ID
        )
        return thanksLetterUser
    }
}
