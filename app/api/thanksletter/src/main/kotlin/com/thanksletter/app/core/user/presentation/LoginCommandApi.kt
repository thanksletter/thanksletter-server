package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredRefreshTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createLoginStateCookie
import com.thanksletter.app.core.user.presentation.response.AuthorizationUrlResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.social.SocialProvider
import com.thanksletter.modules.auth.social.SocialProvider.GOOGLE
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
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
    fun createKakaoAuthorizationUrl(
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?,
        response: HttpServletResponse
    ): ApiResponse<AuthorizationUrlResponse> {
        return createAuthorizationUrl(
            provider = KAKAO,
            stateCookie = stateCookie,
            response = response
        )
    }

    @GetMapping(path = ["/login/google"])
    fun createGoogleAuthorizationUrl(
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?,
        response: HttpServletResponse
    ): ApiResponse<AuthorizationUrlResponse> {
        return createAuthorizationUrl(
            provider = GOOGLE,
            stateCookie = stateCookie,
            response = response
        )
    }

    @PostMapping(path = ["/logout"])
    fun logout(
        @CookieValue(name = REFRESH_TOKEN_COOKIE_NAME, required = false) refreshToken: String?,
        response: HttpServletResponse
    ): ApiResponse<Unit> {
        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = refreshToken)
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

    private fun createAuthorizationUrl(
        provider: SocialProvider,
        stateCookie: String?,
        response: HttpServletResponse
    ): ApiResponse<AuthorizationUrlResponse> {
        val authorization = loginFacade.createAuthorization(
            provider = provider,
            previousState = stateCookie
        )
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
