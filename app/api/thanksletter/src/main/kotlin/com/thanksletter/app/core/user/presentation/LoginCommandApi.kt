package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createLoginStateCookie
import com.thanksletter.app.core.user.presentation.response.AuthorizationUrlResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/auth"])
class LoginCommandApi(
    private val loginFacade: LoginFacade
) {

    @GetMapping(path = ["/login"])
    fun createAuthorizationUrl(response: HttpServletResponse): ApiResponse<AuthorizationUrlResponse> {
        val authorization = loginFacade.createAuthorization()
        response.addHeader(
            SET_COOKIE,
            createLoginStateCookie(
                state = authorization.state,
                maxAge = authorization.stateExpiration
            ).toString()
        )
        val payload = AuthorizationUrlResponse(authorizationUrl = authorization.authorizationUrl)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
