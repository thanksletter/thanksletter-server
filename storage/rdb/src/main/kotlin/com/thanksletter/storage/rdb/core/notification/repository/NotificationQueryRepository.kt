package com.thanksletter.storage.rdb.core.notification.repository

import com.thanksletter.storage.rdb.core.notification.entity.NotificationJpaEntity

interface NotificationQueryRepository {
    fun findByUserSeqAndCursor(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<NotificationJpaEntity>

    fun countUnreadByUserSeq(userSeq: Long): Long

    fun existsByNotificationSeqAndUserSeq(
        notificationSeq: Long,
        userSeq: Long
    ): Boolean
}
