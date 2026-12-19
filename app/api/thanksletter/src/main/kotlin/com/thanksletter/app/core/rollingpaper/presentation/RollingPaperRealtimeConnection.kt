package com.thanksletter.app.core.rollingpaper.presentation

import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.WebSocketMessage
import org.springframework.web.socket.WebSocketSession

class RollingPaperRealtimeConnection(
    private val session: WebSocketSession,
    val rollingPaperId: String,
    val userSeq: Long,
    val loginSessionId: String,
    private val sendExecutor: Executor,
    private val onSendFailure: (RollingPaperRealtimeConnection) -> Unit,
    connectedAt: Long
) {

    companion object {
        private const val SEND_BUFFER_SIZE_LIMIT = 65_536
        private const val MESSAGE_COUNT_LIMIT = 20
        private const val MESSAGE_WINDOW_MILLIS = 1_000L
        private const val PONG_TIMEOUT_MILLIS = 60_000L
    }

    private val pendingMessages = ConcurrentLinkedQueue<WebSocketMessage<*>>()
    private val pendingBytes = AtomicInteger()
    private val sending = AtomicBoolean()
    private val closed = AtomicBoolean()
    private var messageWindowStartedAt = connectedAt
    private var messageCount = 0

    @Volatile
    private var lastPongAt = connectedAt

    val id: String
        get() = session.id

    fun send(message: WebSocketMessage<*>): Boolean {
        if (closed.get()) {
            return true
        }
        if (pendingBytes.addAndGet(message.payloadLength) > SEND_BUFFER_SIZE_LIMIT) {
            pendingBytes.addAndGet(-message.payloadLength)
            return false
        }
        pendingMessages.add(message)
        scheduleSending()
        return true
    }

    fun allowMessage(now: Long): Boolean {
        if (now - messageWindowStartedAt >= MESSAGE_WINDOW_MILLIS) {
            messageWindowStartedAt = now
            messageCount = 0
        }
        messageCount += 1
        return messageCount <= MESSAGE_COUNT_LIMIT
    }

    fun receivePong(now: Long) {
        lastPongAt = now
    }

    fun isPongExpired(now: Long): Boolean {
        return now - lastPongAt > PONG_TIMEOUT_MILLIS
    }

    fun close(status: CloseStatus) {
        if (!closed.compareAndSet(false, true)) {
            return
        }
        pendingMessages.clear()
        try {
            session.close(status)
        } catch (exception: IOException) {
            return
        }
    }

    private fun scheduleSending() {
        if (!sending.compareAndSet(false, true)) {
            return
        }
        try {
            sendExecutor.execute { sendPendingMessages() }
        } catch (exception: RejectedExecutionException) {
            sending.set(false)
            onSendFailure(this)
        }
    }

    private fun sendPendingMessages() {
        try {
            while (!closed.get()) {
                val message = pendingMessages.poll() ?: break
                pendingBytes.addAndGet(-message.payloadLength)
                session.sendMessage(message)
            }
        } catch (exception: IOException) {
            sending.set(false)
            onSendFailure(this)
            return
        } catch (exception: IllegalStateException) {
            sending.set(false)
            onSendFailure(this)
            return
        }
        sending.set(false)
        if (pendingMessages.isNotEmpty() && !closed.get()) {
            scheduleSending()
        }
    }
}
