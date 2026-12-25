package com.thanksletter.app.core.notification.application.dto.query

import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.storage.rdb.core.notification.entity.NotificationJpaEntity
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit.SECONDS

data class NotificationDto(
    val notificationSeq: Long,
    val type: NotificationType,
    val message: String,
    val targetId: String?,
    val createdAt: LocalDateTime,
    val readAt: LocalDateTime?
) {

    companion object {
        fun from(notification: NotificationJpaEntity): NotificationDto {
            return NotificationDto(
                notificationSeq = notification.seq!!,
                type = notification.notificationType,
                message = notification.message,
                targetId = notification.targetId,
                createdAt = notification.createdAt!!.truncatedTo(SECONDS),
                readAt = notification.readAt
            )
        }
    }
}
