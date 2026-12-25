package com.thanksletter.app.core.notification.websocket

data class NotificationConnectionEvent(
    val type: NotificationConnectionEventType,
    val instanceId: String,
    val userSeq: Long,
    val loginSessionId: String? = null,
    val message: String? = null
)
