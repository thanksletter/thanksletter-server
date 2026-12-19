package com.thanksletter.storage.rdb.core.guestnote.repository

import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.guestnote.entity.QGuestNoteJpaEntity.guestNoteJpaEntity as g
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : GuestNoteQueryRepository {

    override fun findUnacceptedSeqsExpiredBeforeForUpdate(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return findSeqsExpiredBeforeForUpdate(
            acceptedCondition = g._acceptedAt.isNull,
            expiredBefore = expiredBefore,
            size = size
        )
    }

    override fun findAcceptedSeqsExpiredBeforeForUpdate(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return findSeqsExpiredBeforeForUpdate(
            acceptedCondition = g._acceptedAt.isNotNull,
            expiredBefore = expiredBefore,
            size = size
        )
    }

    private fun findSeqsExpiredBeforeForUpdate(
        acceptedCondition: BooleanExpression,
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(g.seq)
            .from(g)
            .where(g.expiresAt.loe(expiredBefore), acceptedCondition)
            .orderBy(g.expiresAt.asc(), g.seq.asc())
            .setLockMode(PESSIMISTIC_WRITE)
            .limit(size.toLong())
            .fetch()
    }
}
