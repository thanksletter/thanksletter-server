package com.thanksletter.app.core.rollingpaper.websocket

import com.thanksletter.app.common.websocket.WebSocketSessionAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.common.websocket.WebSocketSessionAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.modules.api.exception.BusinessException
import com.thanksletter.modules.api.log.RequestLogAttributes.recordError
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.http.HttpStatusCode
import org.springframework.http.server.ServerHttpRequest
import org.springframework.http.server.ServerHttpResponse
import org.springframework.http.server.ServletServerHttpRequest
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE
import org.springframework.web.socket.WebSocketHandler
import org.springframework.web.socket.server.HandshakeInterceptor
import org.springframework.web.util.UriTemplate

@Component
class RollingPaperCursorHandshakeInterceptor(
    private val rollingPaperQueryUseCase: RollingPaperQueryUseCase
) : HandshakeInterceptor {

    companion object {
        const val ROLLING_PAPER_ID_ATTRIBUTE = "rollingPaperId"
    }

    override fun beforeHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        attributes: MutableMap<String, Any>
    ): Boolean {
        val servletRequest = (request as ServletServerHttpRequest).servletRequest
        val pathPattern = servletRequest.getAttribute(BEST_MATCHING_PATTERN_ATTRIBUTE) as String
        val rollingPaperId = UriTemplate(pathPattern).match(servletRequest.requestURI)
            .getValue(ROLLING_PAPER_ID_ATTRIBUTE)
        val tlUser = ThanksLetterUser.of(
            userSeq = attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
            sessionId = attributes.getValue(LOGIN_SESSION_ID_ATTRIBUTE) as String
        )
        try {
            rollingPaperQueryUseCase.validateRollingPaperCursorParticipant(
                rollingPaperId = rollingPaperId,
                tlUser = tlUser
            )
            attributes[ROLLING_PAPER_ID_ATTRIBUTE] = rollingPaperId
            return true
        } catch (exception: BusinessException) {
            recordError(
                codeAndMessage = exception.codeAndMessage,
                exception = exception
            )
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
