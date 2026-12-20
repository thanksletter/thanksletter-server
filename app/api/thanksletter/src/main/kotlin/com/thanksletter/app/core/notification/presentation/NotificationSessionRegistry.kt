package com.thanksletter.app.core.notification.presentation

import java.util.concurrent.ConcurrentHashMap
import org.springframework.stereotype.Component

@Component
class NotificationSessionRegistry {

    private val connectionsByUserSeq = ConcurrentHashMap<Long, ConcurrentHashMap<String, NotificationConnection>>()

    fun joinConnection(connection: NotificationConnection) {
        connectionsByUserSeq.compute(connection.userSeq) { _, connections ->
            val joinedConnections = connections ?: ConcurrentHashMap()
            joinedConnections[connection.id] = connection
            joinedConnections
        }
    }

    fun leaveConnection(
        userSeq: Long,
        connectionId: String
    ) {
        connectionsByUserSeq.computeIfPresent(userSeq) { _, connections ->
            connections.remove(connectionId)
            connections.ifEmpty { null }
        }
    }

    fun findConnection(
        userSeq: Long,
        connectionId: String
    ): NotificationConnection? {
        return connectionsByUserSeq[userSeq]?.get(connectionId)
    }

    fun findConnections(userSeq: Long): List<NotificationConnection> {
        val connections = connectionsByUserSeq[userSeq] ?: return emptyList()
        return ArrayList(connections.values)
    }

    fun findAllConnections(): List<NotificationConnection> {
        return connectionsByUserSeq.values.flatMap { ArrayList(it.values) }
    }
}
