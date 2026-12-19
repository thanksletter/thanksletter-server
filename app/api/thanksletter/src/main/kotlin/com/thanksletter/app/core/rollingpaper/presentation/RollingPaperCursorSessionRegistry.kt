package com.thanksletter.app.core.rollingpaper.presentation

import java.util.concurrent.ConcurrentHashMap
import org.springframework.stereotype.Component

@Component
class RollingPaperCursorSessionRegistry {

    private val connectionsByRollingPaperId =
        ConcurrentHashMap<String, ConcurrentHashMap<String, RollingPaperCursorConnection>>()

    fun joinConnection(connection: RollingPaperCursorConnection) {
        connectionsByRollingPaperId.compute(connection.rollingPaperId) { _, connections ->
            val joinedConnections = connections ?: ConcurrentHashMap()
            joinedConnections[connection.id] = connection
            joinedConnections
        }
    }

    fun leaveConnection(
        rollingPaperId: String,
        connectionId: String
    ) {
        connectionsByRollingPaperId.computeIfPresent(rollingPaperId) { _, connections ->
            connections.remove(connectionId)
            connections.ifEmpty { null }
        }
    }

    fun findConnection(
        rollingPaperId: String,
        connectionId: String
    ): RollingPaperCursorConnection? {
        return connectionsByRollingPaperId[rollingPaperId]?.get(connectionId)
    }

    fun findConnections(rollingPaperId: String): List<RollingPaperCursorConnection> {
        val connections = connectionsByRollingPaperId[rollingPaperId] ?: return emptyList()
        return ArrayList(connections.values)
    }

    fun findAllConnections(): List<RollingPaperCursorConnection> {
        return connectionsByRollingPaperId.values.flatMap { ArrayList(it.values) }
    }
}
