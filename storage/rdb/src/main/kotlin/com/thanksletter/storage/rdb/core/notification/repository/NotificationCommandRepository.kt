package com.thanksletter.storage.rdb.core.notification.repository

import com.thanksletter.storage.rdb.core.notification.entity.NotificationJpaEntity
import java.time.LocalDateTime

interface NotificationCommandRepository {
    fun save(notification: NotificationJpaEntity): NotificationJpaEntity

    fun markReadByNotificationSeqAndUserSeq(
        notificationSeq: Long,
        userSeq: Long,
        readAt: LocalDateTime
    ): Long

    fun markAllReadByUserSeq(
        userSeq: Long,
        readAt: LocalDateTime
    ): Long
}
