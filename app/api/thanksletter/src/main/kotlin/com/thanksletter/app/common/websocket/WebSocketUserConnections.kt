package com.thanksletter.app.common.websocket

import java.util.concurrent.ConcurrentHashMap

class WebSocketUserConnections<C : WebSocketConnection>(
    private val connectionCountLimit: Int
) {

    private val activeConnectionsByUserSeq = ConcurrentHashMap<Long, LinkedHashMap<String, C>>()

    fun activateConnection(connection: C): List<C> {
        val exceededConnections = mutableListOf<C>()
        activeConnectionsByUserSeq.compute(connection.userSeq) { _, connections ->
            val activeConnections = connections ?: LinkedHashMap()
            if (connection.activate()) {
                activeConnections[connection.id] = connection
            }
            exceededConnections.addAll(activeConnections.values.toList().dropLast(connectionCountLimit))
            exceededConnections.forEach {
                it.deactivate()
                activeConnections.remove(it.id)
            }
            activeConnections.ifEmpty { null }
        }
        return exceededConnections
    }

    fun deactivateConnection(connection: C) {
        activeConnectionsByUserSeq.compute(connection.userSeq) { _, connections ->
            connection.deactivate()
            connections?.remove(connection.id)
            connections?.ifEmpty { null }
        }
    }
}
