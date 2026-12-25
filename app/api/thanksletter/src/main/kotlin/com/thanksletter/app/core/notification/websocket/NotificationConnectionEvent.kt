package com.thanksletter.app.core.notification.websocket

import com.thanksletter.domain.notification.NotificationConnectionEventType

data class NotificationConnectionEvent(
    val type: NotificationConnectionEventType,
    val instanceId: String,
    val userSeq: Long,
    val loginSessionId: String? = null,
    val message: String? = null
)
