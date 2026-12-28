package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.common.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS
import com.thanksletter.app.core.user.application.dto.command.LoginCommand
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredLoginStateCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createRefreshTokenCookie
import com.thanksletter.app.log
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.api.exception.BusinessException
import com.thanksletter.modules.api.log.RequestLogAttributes.recordError
import com.thanksletter.modules.auth.social.SocialProvider.GOOGLE
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.support.log.ExceptionSummary.summarize
import java.net.URI
import java.time.Instant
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
        const val TERMS_AGREEMENT_REDIRECT_PATH = "/login/terms"
        const val LOGIN_ERROR_PARAMETER_NAME = "loginError"
        const val LOGIN_CANCELED_PARAMETER_NAME = "loginCanceled"
        const val ERROR_PARAMETER_NAME = "error"
        const val KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME = "error_description"
        const val ACCESS_DENIED_ERROR = "access_denied"
        const val KAKAO_LOGIN_CANCELED_ERROR_DESCRIPTION = "User denied access"
        const val KAKAO_UNDER_14_ERROR_DESCRIPTION = "Not allowed under age 14"
        private const val MIN_SERVER_ERROR_CODE = 500
    }

    @GetMapping(path = ["/login/callback"])
    fun loginWithKakao(
        @RequestParam(name = "code", required = false) code: String?,
        @RequestParam(name = "state", required = false) state: String?,
        @RequestParam(name = ERROR_PARAMETER_NAME, required = false) error: String?,
        @RequestParam(name = KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME, required = false) errorDescription: String?,
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?
    ): ResponseEntity<Unit> {
        val command = validator.validateLoginCallbackRequest(
            provider = KAKAO,
            code = code,
            state = state,
            stateCookie = stateCookie,
            error = error,
            errorDescription = errorDescription,
            requestedAt = Instant.now()
        )
        return createLoginSuccessRedirect(command = command)
    }

    @GetMapping(
        path = ["/login/callback"],
        params = [
            "$ERROR_PARAMETER_NAME=$ACCESS_DENIED_ERROR",
            "$KAKAO_ERROR_DESCRIPTION_PARAMETER_NAME=$KAKAO_LOGIN_CANCELED_ERROR_DESCRIPTION"
        ]
    )
    fun cancelKakaoLogin(
        @RequestParam(name = "state", required = false) state: String?,
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?
    ): ResponseEntity<Unit> {
        return createLoginCanceledRedirect(
            state = state,
            stateCookie = stateCookie
        )
    }

    @GetMapping(path = ["/login/google/callback"])
    fun loginWithGoogle(
        @RequestParam(name = "code", required = false) code: String?,
        @RequestParam(name = "state", required = false) state: String?,
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?
    ): ResponseEntity<Unit> {
        val command = validator.validateLoginCallbackRequest(
            provider = GOOGLE,
            code = code,
            state = state,
            stateCookie = stateCookie,
            error = null,
            errorDescription = null,
            requestedAt = Instant.now()
        )
        return createLoginSuccessRedirect(command = command)
    }

    @GetMapping(
        path = ["/login/google/callback"],
        params = ["$ERROR_PARAMETER_NAME=$ACCESS_DENIED_ERROR"]
    )
    fun cancelGoogleLogin(
        @RequestParam(name = "state", required = false) state: String?,
        @CookieValue(name = LOGIN_STATE_COOKIE_NAME, required = false) stateCookie: String?
    ): ResponseEntity<Unit> {
        return createLoginCanceledRedirect(
            state = state,
            stateCookie = stateCookie
        )
    }

    @ExceptionHandler(BusinessException::class)
    fun handleBusinessException(exception: BusinessException): ResponseEntity<Unit> {
        logLoginFailure(
            codeAndMessage = exception.codeAndMessage,
            exception = exception
        )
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

    private fun createLoginSuccessRedirect(command: LoginCommand): ResponseEntity<Unit> {
        val loginResult = loginFacade.login(command = command)
        val redirectPath = if (loginResult.termsAgreed) LOGIN_REDIRECT_PATH else TERMS_AGREEMENT_REDIRECT_PATH
        return ResponseEntity.status(FOUND)
            .location(URI.create(redirectPath))
            .header(
                SET_COOKIE,
                createAccessTokenCookie(thanksLetterToken = loginResult.token).toString(),
                createRefreshTokenCookie(thanksLetterToken = loginResult.token).toString(),
                createExpiredLoginStateCookie().toString()
            )
            .build()
    }

    private fun createLoginCanceledRedirect(
        state: String?,
        stateCookie: String?
    ): ResponseEntity<Unit> {
        val location = UriComponentsBuilder.fromPath(LOGIN_REDIRECT_PATH)
            .queryParam(LOGIN_CANCELED_PARAMETER_NAME, true)
            .build()
            .toUri()
        val redirect = ResponseEntity.status(FOUND)
            .location(location)
        if (state == stateCookie) {
            redirect.header(
                SET_COOKIE,
                createExpiredLoginStateCookie().toString()
            )
        }
        return redirect.build()
    }

    private fun logLoginFailure(
        codeAndMessage: CodeAndMessage,
        exception: Exception
    ) {
        recordError(
            codeAndMessage = codeAndMessage,
            exception = exception
        )
        if (MIN_SERVER_ERROR_CODE <= codeAndMessage.code) {
            log.error(
                "소셜 로그인을 처리하던 중 서버 오류가 발생했습니다. 오류 코드: {}, 원인: {}",
                codeAndMessage.name,
                summarize(exception = exception)
            )
            return
        }
        log.warn(
            "소셜 로그인을 처리하지 못했습니다. 오류 코드: {}",
            codeAndMessage.name
        )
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
