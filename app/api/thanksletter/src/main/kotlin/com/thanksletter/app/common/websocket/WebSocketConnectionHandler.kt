package com.thanksletter.app.common.websocket

import com.thanksletter.app.log
import com.thanksletter.modules.api.exception.BusinessException
import jakarta.annotation.PreDestroy
import java.util.concurrent.Executor
import org.springframework.dao.DataAccessException
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.PongMessage
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.handler.TextWebSocketHandler

abstract class WebSocketConnectionHandler<C : WebSocketConnection>(
    private val executors: WebSocketExecutors
) : TextWebSocketHandler() {

    companion object {
        private const val PING_INTERVAL_MILLIS = 20_000L
        private const val REVALIDATION_INTERVAL_MILLIS = 60_000L
    }

    protected val sendExecutor: Executor
        get() = executors.sendExecutor

    protected abstract fun findConnection(session: WebSocketSession): C?

    protected abstract fun findAllConnections(): List<C>

    protected abstract fun joinConnection(connection: C)

    protected abstract fun leaveConnection(connection: C)

    protected abstract fun validateConnection(connection: C)

    @PreDestroy
    fun shutdownExecutors() {
        executors.shutdown()
    }

    override fun handlePongMessage(
        session: WebSocketSession,
        message: PongMessage
    ) {
        findConnection(session = session)?.receivePong(now = System.currentTimeMillis())
    }

    @Scheduled(fixedDelay = PING_INTERVAL_MILLIS)
    fun pingConnections() {
        val now = System.currentTimeMillis()
        findAllConnections()
            .filterNot { it.ping(now = now) }
            .forEach { closeUnreliableConnection(connection = it) }
    }

    @Scheduled(fixedDelay = REVALIDATION_INTERVAL_MILLIS)
    fun scheduleRevalidation() {
        executors.revalidate { revalidateConnections() }
    }

    protected fun openConnection(
        session: WebSocketSession,
        connection: C
    ) {
        WebSocketSessionSettings.apply(session = session)
        joinConnection(connection = connection)
        if (checkConnection(connection = connection)) {
            connection.activate()
        }
    }

    protected fun sendMessage(
        receivers: List<C>,
        message: String
    ) {
        if (receivers.isEmpty()) {
            return
        }
        val textMessage = TextMessage(message.toByteArray())
        receivers
            .filterNot { it.send(message = textMessage) }
            .forEach { closeUnreliableConnection(connection = it) }
    }

    protected fun closeConnections(connections: List<C>) {
        connections.forEach {
            closeConnection(
                connection = it,
                status = CloseStatus.POLICY_VIOLATION
            )
        }
    }

    protected fun closeUnreliableConnection(connection: C) {
        closeConnection(
            connection = connection,
            status = CloseStatus.SESSION_NOT_RELIABLE
        )
    }

    protected fun closeConnection(
        connection: C,
        status: CloseStatus
    ) {
        leaveConnection(connection = connection)
        connection.close(status = status)
    }

    private fun checkConnection(connection: C): Boolean {
        try {
            validateConnection(connection = connection)
            return true
        } catch (exception: BusinessException) {
            closeConnection(
                connection = connection,
                status = CloseStatus.POLICY_VIOLATION
            )
            return false
        }
    }

    private fun revalidateConnections() {
        findAllConnections()
            .filter { it.active }
            .forEach {
                try {
                    checkConnection(connection = it)
                } catch (exception: DataAccessException) {
                    log.warn("웹소켓 연결의 로그인 상태를 다시 확인하지 못했습니다. connectionId={}", it.id, exception)
                }
            }
    }
}
