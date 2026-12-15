package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.common.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.facade.LoginFacade.Companion.NICKNAME_CONSENT_STATE_PREFIX
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredLoginStateCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createLoginStateCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createRefreshTokenCookie
import com.thanksletter.app.log
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.api.exception.BusinessException
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.support.log.ExceptionSummary.summarize
import jakarta.servlet.http.HttpServletRequest
import java.net.URI
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.http.HttpStatus.FOUND
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CookieValue
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.util.UriComponentsBuilder

@RestController
@RequestMapping(path = ["/api/auth"])
class LoginCallbackCommandApi(
    private val loginFacade: LoginFacade,
    private val validator: UserClientValidator
) {

    companion object {
        const val LOGIN_REDIRECT_PATH = "/"
        const val LOGIN_ERROR_PARAMETER_NAME = "loginError"
        const val STATE_PARAMETER_NAME = "state"
        const val KAKAO_ERROR_PARAMETER_NAME = "error"
        const val KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME = "error_description"
        const val KAKAO_ACCESS_DENIED_ERROR = "access_denied"
        const val KAKAO_LOGIN_CANCELED_ERROR_DESCRIPTION = "User denied access"
        const val KAKAO_UNDER_14_ERROR_DESCRIPTION = "Not allowed under age 14"
        private const val MIN_SERVER_ERROR_CODE = 500
    }

    @GetMapping(path = ["/login/callback"])
    fun login(
        @RequestParam(name = "code", required = false) code: String?,
        @RequestParam(name = STATE_PARAMETER_NAME, required = false) state: String?,
        @RequestParam(name = KAKAO_ERROR_PARAMETER_NAME, required = false) error: String?,
        @RequestParam(name = KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME, required = false) errorDescription: String?,
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?
    ): ResponseEntity<Unit> {
        val command = validator.validateLoginCallbackRequest(
            code = code,
            state = state,
            stateCookie = stateCookie,
            error = error,
            errorDescription = errorDescription
        )
        val token = loginFacade.login(command = command)
        return ResponseEntity.status(FOUND)
            .location(URI.create(LOGIN_REDIRECT_PATH))
            .header(
                SET_COOKIE,
                createAccessTokenCookie(thanksLetterToken = token).toString(),
                createRefreshTokenCookie(thanksLetterToken = token).toString(),
                createExpiredLoginStateCookie().toString()
            )
            .build()
    }

    @GetMapping(
        path = ["/login/callback"],
        params = [
            "$KAKAO_ERROR_PARAMETER_NAME=$KAKAO_ACCESS_DENIED_ERROR",
            "$KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME=$KAKAO_LOGIN_CANCELED_ERROR_DESCRIPTION"
        ]
    )
    fun cancelLogin(): ResponseEntity<Unit> {
        return ResponseEntity.status(FOUND)
            .location(URI.create(LOGIN_REDIRECT_PATH))
            .header(
                SET_COOKIE,
                createExpiredLoginStateCookie().toString()
            )
            .build()
    }

    @ExceptionHandler(BusinessException::class)
    fun handleBusinessException(
        exception: BusinessException,
        request: HttpServletRequest
    ): ResponseEntity<Unit> {
        logLoginFailure(
            codeAndMessage = exception.codeAndMessage,
            exception = exception
        )
        if (exception.codeAndMessage == SOCIAL_NICKNAME_REQUIRED && !isNicknameConsentRequested(request = request)) {
            return createNicknameConsentRedirect()
        }
        return createLoginFailureRedirect(codeAndMessage = exception.codeAndMessage)
    }

    @ExceptionHandler(LockTypeException::class)
    fun handleLockTypeException(exception: LockTypeException): ResponseEntity<Unit> {
        logLoginFailure(
            codeAndMessage = REQUEST_IN_PROGRESS,
            exception = exception
        )
        return createLoginFailureRedirect(codeAndMessage = REQUEST_IN_PROGRESS)
    }

    private fun logLoginFailure(
        codeAndMessage: CodeAndMessage,
        exception: Exception
    ) {
        if (MIN_SERVER_ERROR_CODE <= codeAndMessage.code) {
            log.error(
                "카카오 로그인을 처리하던 중 서버 오류가 발생했습니다. 오류 코드: {}, 원인: {}",
                codeAndMessage.name,
                summarize(exception = exception)
            )
            return
        }
        log.warn(
            "카카오 로그인을 처리하지 못했습니다. 오류 코드: {}",
            codeAndMessage.name
        )
    }

    private fun isNicknameConsentRequested(request: HttpServletRequest): Boolean {
        return request.getParameter(STATE_PARAMETER_NAME).orEmpty().startsWith(prefix = NICKNAME_CONSENT_STATE_PREFIX)
    }

    private fun createNicknameConsentRedirect(): ResponseEntity<Unit> {
        val authorization = loginFacade.createNicknameConsentAuthorization()
        return ResponseEntity.status(FOUND)
            .location(URI.create(authorization.authorizationUrl))
            .header(
                SET_COOKIE,
                createLoginStateCookie(
                    state = authorization.state,
                    maxAge = authorization.stateExpiration
                ).toString()
            )
            .build()
    }

    private fun createLoginFailureRedirect(codeAndMessage: CodeAndMessage): ResponseEntity<Unit> {
        val location = UriComponentsBuilder.fromPath(LOGIN_REDIRECT_PATH)
            .queryParam(LOGIN_ERROR_PARAMETER_NAME, codeAndMessage.name)
            .build()
            .toUri()
        return ResponseEntity.status(FOUND)
            .location(location)
            .build()
    }
}
