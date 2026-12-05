package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredRefreshTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createLoginStateCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createRefreshTokenCookie
import com.thanksletter.app.core.user.presentation.response.AuthorizationUrlResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.web.bind.annotation.CookieValue
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/auth"])
class LoginCommandApi(
    private val loginFacade: LoginFacade,
    private val tokenCommandService: TokenCommandUseCase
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

    @PostMapping(path = ["/refresh"])
    fun reissueToken(
        @CookieValue(name = REFRESH_TOKEN_COOKIE_NAME, required = false) refreshToken: String?,
        response: HttpServletResponse
    ): ApiResponse<Unit> {
        val token = tokenCommandService.reissueToken(refreshToken = refreshToken)
        response.addHeader(
            SET_COOKIE,
            createAccessTokenCookie(thanksLetterToken = token).toString()
        )
        response.addHeader(
            SET_COOKIE,
            createRefreshTokenCookie(thanksLetterToken = token).toString()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/logout"])
    fun logout(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        response: HttpServletResponse
    ): ApiResponse<Unit> {
        tokenCommandService.deleteLoginSession(tlUser = thanksLetterUser)
        response.addHeader(
            SET_COOKIE,
            createExpiredAccessTokenCookie().toString()
        )
        response.addHeader(
            SET_COOKIE,
            createExpiredRefreshTokenCookie().toString()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
