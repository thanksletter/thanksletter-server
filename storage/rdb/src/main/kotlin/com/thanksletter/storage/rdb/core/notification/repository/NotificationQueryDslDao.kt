package com.thanksletter.storage.rdb.core.notification.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.notification.entity.NotificationJpaEntity
import com.thanksletter.storage.rdb.core.notification.entity.QNotificationJpaEntity.notificationJpaEntity as nt
import org.springframework.stereotype.Repository

@Repository
internal class NotificationQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NotificationQueryRepository {

    override fun findByUserSeqAndCursor(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<NotificationJpaEntity> {
        return queryFactory.selectFrom(nt)
            .where(
                nt.userSeq.eq(userSeq),
                nt._deleted.isFalse,
                index?.let { nt.seq.lt(it) }
            )
            .orderBy(nt.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun countUnreadByUserSeq(userSeq: Long): Long {
        return queryFactory.select(nt.seq.count())
            .from(nt)
            .where(
                nt.userSeq.eq(userSeq),
                nt._deleted.isFalse,
                nt._readAt.isNull
            )
            .fetchOne()!!
    }

    override fun existsByNotificationSeqAndUserSeq(
        notificationSeq: Long,
        userSeq: Long
    ): Boolean {
        val found = queryFactory.selectOne()
            .from(nt)
            .where(
                nt.seq.eq(notificationSeq),
                nt.userSeq.eq(userSeq),
                nt._deleted.isFalse
            )
            .fetchFirst()
        return found != null
    }
}
