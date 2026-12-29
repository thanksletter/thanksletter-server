package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredAccessTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createExpiredRefreshTokenCookie
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.createRefreshTokenCookie
import com.thanksletter.app.log
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.log.RequestLogAttributes.recordError
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.api.response.ErrorResponse
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CookieValue
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/auth"])
class TokenCommandApi(
    private val tokenCommandService: TokenCommandUseCase
) {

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

    @ExceptionHandler(UserTypeException::class)
    fun handleReissueFailure(exception: UserTypeException): ResponseEntity<ErrorResponse> {
        val codeAndMessage = exception.codeAndMessage
        recordError(
            codeAndMessage = codeAndMessage,
            exception = exception
        )
        log.warn(
            "요청을 처리하지 못했습니다. 오류 코드: {}",
            codeAndMessage.name
        )
        return ResponseEntity.status(codeAndMessage.code)
            .header(
                SET_COOKIE,
                createExpiredAccessTokenCookie().toString(),
                createExpiredRefreshTokenCookie().toString()
            )
            .body(ErrorResponse.from(codeAndMessage = codeAndMessage))
    }
}
