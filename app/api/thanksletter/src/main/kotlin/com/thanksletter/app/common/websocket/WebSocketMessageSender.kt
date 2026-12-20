package com.thanksletter.app.common.websocket

import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.WebSocketMessage
import org.springframework.web.socket.WebSocketSession

class WebSocketMessageSender(
    private val session: WebSocketSession,
    private val sendExecutor: Executor,
    private val onSendFailure: () -> Unit
) {

    companion object {
        private const val SEND_BUFFER_SIZE_LIMIT = 65_536
        private const val SEND_BATCH_SIZE = 32
    }

    private val pendingMessages = ConcurrentLinkedQueue<WebSocketMessage<*>>()
    private val pendingBytes = AtomicInteger()
    private val sending = AtomicBoolean()
    private val closed = AtomicBoolean()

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
            onSendFailure()
        }
    }

    private fun sendPendingMessages() {
        while (sendMessageBatch()) {
            if (!hasPendingMessages()) {
                sending.set(false)
                if (!hasPendingMessages() || !sending.compareAndSet(false, true)) {
                    return
                }
            }
            if (scheduleNextBatch()) {
                return
            }
        }
        sending.set(false)
        onSendFailure()
    }

    private fun sendMessageBatch(): Boolean {
        try {
            var sentCount = 0
            while (sentCount < SEND_BATCH_SIZE && !closed.get()) {
                val message = pendingMessages.poll() ?: break
                pendingBytes.addAndGet(-message.payloadLength)
                session.sendMessage(message)
                sentCount += 1
            }
            return true
        } catch (exception: IOException) {
            return false
        } catch (exception: IllegalStateException) {
            return false
        }
    }

    private fun hasPendingMessages(): Boolean {
        return pendingMessages.isNotEmpty() && !closed.get()
    }

    private fun scheduleNextBatch(): Boolean {
        try {
            sendExecutor.execute { sendPendingMessages() }
            return true
        } catch (exception: RejectedExecutionException) {
            return false
        }
    }
}
