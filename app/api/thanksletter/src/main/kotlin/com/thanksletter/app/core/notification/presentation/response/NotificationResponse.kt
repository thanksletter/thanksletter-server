package com.thanksletter.app.core.notification.presentation.response

import com.thanksletter.app.core.notification.application.dto.query.NotificationDto
import com.thanksletter.domain.notification.NotificationType
import java.time.Instant
import java.time.ZoneOffset.UTC

class NotificationResponse(
    val notificationSeq: Long,
    val type: NotificationType,
    val message: String,
    val targetId: String?,
    val read: Boolean,
    val createdAt: Instant
) {

    companion object {
        fun from(notification: NotificationDto): NotificationResponse {
            return NotificationResponse(
                notificationSeq = notification.notificationSeq,
                type = notification.type,
                message = notification.message,
                targetId = notification.targetId,
                read = notification.readAt != null,
                createdAt = notification.createdAt.toInstant(UTC)
            )
        }
    }
}
