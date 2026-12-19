package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ACCESS_TOKEN_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ROLLING_PAPER_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ROLLING_PAPER_REALTIME_PATH
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.modules.api.exception.BusinessException
import org.springframework.http.HttpStatusCode
import org.springframework.http.server.ServerHttpRequest
import org.springframework.http.server.ServerHttpResponse
import org.springframework.http.server.ServletServerHttpRequest
import org.springframework.stereotype.Component
import org.springframework.web.socket.WebSocketHandler
import org.springframework.web.socket.server.HandshakeInterceptor
import org.springframework.web.util.UriTemplate
import org.springframework.web.util.WebUtils

@Component
class RollingPaperRealtimeHandshakeInterceptor(
    private val tokenQueryUseCase: TokenQueryUseCase,
    private val rollingPaperQueryUseCase: RollingPaperQueryUseCase
) : HandshakeInterceptor {

    companion object {
        private val ROLLING_PAPER_REALTIME_PATH_TEMPLATE = UriTemplate(ROLLING_PAPER_REALTIME_PATH)
    }

    override fun beforeHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        attributes: MutableMap<String, Any>
    ): Boolean {
        val servletRequest = (request as ServletServerHttpRequest).servletRequest
        val accessToken = WebUtils.getCookie(servletRequest, ACCESS_TOKEN_COOKIE_NAME)?.value
        val rollingPaperId = ROLLING_PAPER_REALTIME_PATH_TEMPLATE.match(servletRequest.requestURI)
            .getValue(ROLLING_PAPER_ID_ATTRIBUTE)
        try {
            val tlUser = tokenQueryUseCase.findLoginUserByAccessToken(accessToken = accessToken)
            rollingPaperQueryUseCase.validateRollingPaperRealtimeMember(
                rollingPaperId = rollingPaperId,
                tlUser = tlUser
            )
            attributes[ROLLING_PAPER_ID_ATTRIBUTE] = rollingPaperId
            attributes[USER_SEQ_ATTRIBUTE] = tlUser.userSeq
            attributes[LOGIN_SESSION_ID_ATTRIBUTE] = tlUser.sessionId
            attributes[ACCESS_TOKEN_ATTRIBUTE] = accessToken.orEmpty()
            return true
        } catch (exception: BusinessException) {
            response.setStatusCode(HttpStatusCode.valueOf(exception.codeAndMessage.code))
            return false
        }
    }

    override fun afterHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        exception: Exception?
    ) {
    }
}
