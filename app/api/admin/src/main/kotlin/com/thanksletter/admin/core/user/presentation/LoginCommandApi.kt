package com.thanksletter.admin.core.user.presentation

import com.thanksletter.admin.core.user.application.command.LoginCommand
import com.thanksletter.admin.core.user.facade.UserFacade
import com.thanksletter.admin.core.user.presentation.response.AuthorizationUrlResponse
import com.thanksletter.admin.core.user.presentation.response.TokenResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import jakarta.servlet.http.HttpServletResponse
import java.time.Duration
import java.time.Instant
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.http.ResponseCookie
import org.springframework.web.bind.annotation.CookieValue
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/auth"])
class LoginCommandApi(
    private val userFacade: UserFacade,
    private val validator: LoginClientValidator
) {

    companion object {
        const val LOGIN_STATE_COOKIE_NAME = "login_state"
        private const val LOGIN_STATE_COOKIE_PATH = "/api/auth/login"
        private const val LOGIN_STATE_COOKIE_SAME_SITE = "Lax"
    }

    @GetMapping(path = ["/login"])
    fun createAuthorizationUrl(response: HttpServletResponse): ApiResponse<AuthorizationUrlResponse> {
        val authorization = userFacade.createAuthorization()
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

    @GetMapping(path = ["/login/callback"])
    fun login(
        @RequestParam(name = "code") code: String,
        @RequestParam(name = "state") state: String,
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?,
        response: HttpServletResponse
    ): ApiResponse<TokenResponse> {
        validator.validateCallbackParameters(
            code = code,
            state = state
        )
        val token = userFacade.login(
            command = LoginCommand(
                code = code,
                state = state,
                stateCookie = stateCookie,
                requestedAt = Instant.now()
            )
        )
        response.addHeader(
            SET_COOKIE,
            createLoginStateCookie(
                state = "",
                maxAge = Duration.ZERO
            ).toString()
        )
        val payload = TokenResponse.from(thanksLetterToken = token)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    private fun createLoginStateCookie(
        state: String,
        maxAge: Duration
    ): ResponseCookie {
        return ResponseCookie.from(
            LOGIN_STATE_COOKIE_NAME,
            state
        )
            .httpOnly(true)
            .secure(true)
            .sameSite(LOGIN_STATE_COOKIE_SAME_SITE)
            .path(LOGIN_STATE_COOKIE_PATH)
            .maxAge(maxAge)
            .build()
    }
}
