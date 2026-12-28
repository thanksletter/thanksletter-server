package com.thanksletter.app.common.websocket

import com.thanksletter.app.common.websocket.WebSocketSessionAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.common.websocket.WebSocketSessionAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.user.facade.LoginUserFacade
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.modules.api.exception.BusinessException
import com.thanksletter.modules.api.log.RequestLogAttributes.recordError
import org.springframework.http.HttpStatusCode
import org.springframework.http.server.ServerHttpRequest
import org.springframework.http.server.ServerHttpResponse
import org.springframework.http.server.ServletServerHttpRequest
import org.springframework.stereotype.Component
import org.springframework.web.socket.WebSocketHandler
import org.springframework.web.socket.server.HandshakeInterceptor
import org.springframework.web.util.WebUtils

@Component
class LoginHandshakeInterceptor(
    private val loginUserFacade: LoginUserFacade
) : HandshakeInterceptor {

    override fun beforeHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        attributes: MutableMap<String, Any>
    ): Boolean {
        val servletRequest = (request as ServletServerHttpRequest).servletRequest
        val accessToken = WebUtils.getCookie(servletRequest, ACCESS_TOKEN_COOKIE_NAME)?.value
        try {
            val tlUser = loginUserFacade.findTermsAgreedUserByAccessToken(accessToken = accessToken)
            attributes[USER_SEQ_ATTRIBUTE] = tlUser.userSeq
            attributes[LOGIN_SESSION_ID_ATTRIBUTE] = tlUser.sessionId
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
