package com.thanksletter.app.core.notification.presentation

import com.thanksletter.app.common.websocket.WebSocketConnection
import java.util.concurrent.Executor
import org.springframework.web.socket.WebSocketSession

class NotificationConnection(
    session: WebSocketSession,
    userSeq: Long,
    loginSessionId: String,
    sendExecutor: Executor,
    private val onSendFailure: (NotificationConnection) -> Unit,
    connectedAt: Long
) : WebSocketConnection(
    session = session,
    userSeq = userSeq,
    loginSessionId = loginSessionId,
    sendExecutor = sendExecutor,
    connectedAt = connectedAt
) {

    override fun handleSendFailure() {
        onSendFailure(this)
    }
}
