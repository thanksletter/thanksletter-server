package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.common.websocket.WebSocketConnection
import java.util.concurrent.Executor
import org.springframework.web.socket.WebSocketSession

class RollingPaperCursorConnection(
    session: WebSocketSession,
    val rollingPaperId: String,
    userSeq: Long,
    loginSessionId: String,
    sendExecutor: Executor,
    private val onSendFailure: (RollingPaperCursorConnection) -> Unit,
    connectedAt: Long
) : WebSocketConnection(
    session = session,
    userSeq = userSeq,
    loginSessionId = loginSessionId,
    sendExecutor = sendExecutor,
    connectedAt = connectedAt
) {

    companion object {
        private const val MESSAGE_COUNT_LIMIT = 20
        private const val MESSAGE_WINDOW_MILLIS = 1_000L
    }

    private var messageWindowStartedAt = connectedAt
    private var messageCount = 0

    fun allowMessage(now: Long): Boolean {
        if (now - messageWindowStartedAt >= MESSAGE_WINDOW_MILLIS) {
            messageWindowStartedAt = now
            messageCount = 0
        }
        messageCount += 1
        return messageCount <= MESSAGE_COUNT_LIMIT
    }

    override fun handleSendFailure() {
        onSendFailure(this)
    }
}
