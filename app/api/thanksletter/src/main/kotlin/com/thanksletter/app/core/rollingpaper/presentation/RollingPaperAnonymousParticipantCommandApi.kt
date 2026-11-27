package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperAnonymousJoinCommand
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperAnonymousParticipantFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperAnonymousJoinRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.time.Duration
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.http.ResponseCookie
import org.springframework.web.bind.annotation.CookieValue
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/rolling-papers"])
class RollingPaperAnonymousParticipantCommandApi(
    private val rollingPaperAnonymousParticipantFacade: RollingPaperAnonymousParticipantFacade,
    private val validator: RollingPaperClientValidator
) {

    companion object {
        const val ANONYMOUS_KEY_COOKIE_NAME = "anonymous_key"
        private const val ANONYMOUS_KEY_COOKIE_PATH = "/api/rolling-papers"
        private const val ANONYMOUS_KEY_COOKIE_SAME_SITE = "Lax"
        private val ANONYMOUS_KEY_COOKIE_MAX_AGE: Duration = Duration.ofDays(365)
    }

    @PostMapping(path = ["/{rollingPaperId}/anonymous-participants"])
    fun joinAnonymousParticipant(
        @PathVariable(name = "rollingPaperId") rollingPaperId: String,
        @CookieValue(name = ANONYMOUS_KEY_COOKIE_NAME, required = false) anonymousKey: String?,
        @RequestBody request: RollingPaperAnonymousJoinRequest,
        httpServletRequest: HttpServletRequest,
        httpServletResponse: HttpServletResponse
    ): ApiResponse<Unit> {
        validator.validateRollingPaperAnonymousJoinRequest(
            rollingPaperId = rollingPaperId,
            request = request
        )
        val command = RollingPaperAnonymousJoinCommand(
            rollingPaperId = rollingPaperId,
            anonymousKey = anonymousKey?.takeIf { validator.isAnonymousKey(anonymousKey = it) },
            password = request.password,
            clientIp = httpServletRequest.remoteAddr
        )
        val issuedAnonymousKey = rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(command = command)
        httpServletResponse.addHeader(
            SET_COOKIE,
            createAnonymousKeyCookie(anonymousKey = issuedAnonymousKey).toString()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    private fun createAnonymousKeyCookie(anonymousKey: String): ResponseCookie {
        val cookie = ResponseCookie.from(
            ANONYMOUS_KEY_COOKIE_NAME,
            anonymousKey
        )
            .httpOnly(true)
            .secure(true)
            .sameSite(ANONYMOUS_KEY_COOKIE_SAME_SITE)
            .path(ANONYMOUS_KEY_COOKIE_PATH)
            .maxAge(ANONYMOUS_KEY_COOKIE_MAX_AGE)
            .build()
        return cookie
    }
}
