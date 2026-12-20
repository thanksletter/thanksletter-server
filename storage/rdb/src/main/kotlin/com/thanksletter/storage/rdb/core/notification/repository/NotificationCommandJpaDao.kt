package com.thanksletter.storage.rdb.core.notification.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.notification.entity.NotificationJpaEntity
import com.thanksletter.storage.rdb.core.notification.entity.QNotificationJpaEntity.notificationJpaEntity as nt
import jakarta.persistence.EntityManager
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NotificationCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : NotificationCommandRepository {

    override fun save(notification: NotificationJpaEntity): NotificationJpaEntity {
        entityManager.persist(notification)
        return notification
    }

    override fun markReadByNotificationSeqAndUserSeq(
        notificationSeq: Long,
        userSeq: Long,
        readAt: LocalDateTime
    ): Long {
        return queryFactory.update(nt)
            .set(nt._readAt, readAt)
            .set(nt._lastModifiedAt, readAt)
            .where(
                nt.seq.eq(notificationSeq),
                nt.userSeq.eq(userSeq),
                nt._deleted.isFalse,
                nt._readAt.isNull
            )
            .execute()
    }

    override fun markAllReadByUserSeq(
        userSeq: Long,
        readAt: LocalDateTime
    ): Long {
        return queryFactory.update(nt)
            .set(nt._readAt, readAt)
            .set(nt._lastModifiedAt, readAt)
            .where(
                nt.userSeq.eq(userSeq),
                nt._deleted.isFalse,
                nt._readAt.isNull
            )
            .execute()
    }
}
