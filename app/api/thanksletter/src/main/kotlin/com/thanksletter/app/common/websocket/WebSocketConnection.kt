package com.thanksletter.app.common.websocket

import java.util.concurrent.Executor
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.PingMessage
import org.springframework.web.socket.WebSocketMessage
import org.springframework.web.socket.WebSocketSession

abstract class WebSocketConnection(
    private val session: WebSocketSession,
    val userSeq: Long,
    val loginSessionId: String,
    sendExecutor: Executor,
    connectedAt: Long
) {

    companion object {
        private const val PONG_TIMEOUT_MILLIS = 60_000L
    }

    private val sender = WebSocketMessageSender(
        session = session,
        sendExecutor = sendExecutor,
        onSendFailure = { handleSendFailure() }
    )

    @Volatile
    private var lastPongAt = connectedAt

    @Volatile
    var active = false
        private set

    val id: String
        get() = session.id

    fun send(message: WebSocketMessage<*>): Boolean {
        return sender.send(message = message)
    }

    fun ping(now: Long): Boolean {
        return !isPongExpired(now = now) && send(message = PingMessage())
    }

    fun activate() {
        active = true
    }

    fun receivePong(now: Long) {
        lastPongAt = now
    }

    fun isPongExpired(now: Long): Boolean {
        return now - lastPongAt > PONG_TIMEOUT_MILLIS
    }

    fun close(status: CloseStatus) {
        sender.close(status = status)
    }

    protected abstract fun handleSendFailure()
}
