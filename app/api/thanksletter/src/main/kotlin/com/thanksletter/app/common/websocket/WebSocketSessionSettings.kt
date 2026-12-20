package com.thanksletter.app.common.websocket

import jakarta.websocket.Session
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.adapter.NativeWebSocketSession

object WebSocketSessionSettings {

    private const val BLOCKING_SEND_TIMEOUT_PROPERTY = "org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT"
    private const val BLOCKING_SEND_TIMEOUT_MILLIS = 1_000L
    private const val MESSAGE_SIZE_LIMIT = 1_024

    fun apply(session: WebSocketSession) {
        session.textMessageSizeLimit = MESSAGE_SIZE_LIMIT
        session.binaryMessageSizeLimit = MESSAGE_SIZE_LIMIT
        val nativeSession = (session as? NativeWebSocketSession)?.getNativeSession(Session::class.java) ?: return
        nativeSession.userProperties[BLOCKING_SEND_TIMEOUT_PROPERTY] = BLOCKING_SEND_TIMEOUT_MILLIS
    }
}
