package com.thanksletter.app.core.rollingpaper.presentation

import java.util.concurrent.ConcurrentHashMap
import org.springframework.stereotype.Component
import org.springframework.web.socket.WebSocketSession

@Component
class RollingPaperRealtimeSessionRegistry {

    private val sessionsByRollingPaperId = ConcurrentHashMap<String, ConcurrentHashMap<String, WebSocketSession>>()

    fun joinSession(
        rollingPaperId: String,
        session: WebSocketSession
    ) {
        sessionsByRollingPaperId.compute(rollingPaperId) { _, sessions ->
            val joinedSessions = sessions ?: ConcurrentHashMap()
            joinedSessions[session.id] = session
            joinedSessions
        }
    }

    fun leaveSession(
        rollingPaperId: String,
        sessionId: String
    ) {
        sessionsByRollingPaperId.computeIfPresent(rollingPaperId) { _, sessions ->
            sessions.remove(sessionId)
            sessions.ifEmpty { null }
        }
    }

    fun findOtherSessions(
        rollingPaperId: String,
        sessionId: String
    ): List<WebSocketSession> {
        return findSessions(rollingPaperId = rollingPaperId).filter { it.id != sessionId }
    }

    fun findSessions(rollingPaperId: String): List<WebSocketSession> {
        val sessions = sessionsByRollingPaperId[rollingPaperId] ?: return emptyList()
        return sessions.values.toList()
    }
}
