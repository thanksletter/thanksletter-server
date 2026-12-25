package com.thanksletter.app.common.configuration.web

import com.thanksletter.app.common.web.LoginUserArgumentBinder
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.facade.LoginUserFacade
import com.thanksletter.modules.api.paging.CursorPagingArgumentBinder
import org.springframework.context.annotation.Configuration
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class WebConfiguration(
    private val tokenQueryUseCase: TokenQueryUseCase,
    private val loginUserFacade: LoginUserFacade
) : WebMvcConfigurer {

    override fun addArgumentResolvers(argumentBinders: MutableList<HandlerMethodArgumentResolver>) {
        val loginUserArgumentBinder = LoginUserArgumentBinder(
            tokenQueryUseCase = tokenQueryUseCase,
            loginUserFacade = loginUserFacade
        )
        argumentBinders.add(loginUserArgumentBinder)
        argumentBinders.add(CursorPagingArgumentBinder())
    }
}
