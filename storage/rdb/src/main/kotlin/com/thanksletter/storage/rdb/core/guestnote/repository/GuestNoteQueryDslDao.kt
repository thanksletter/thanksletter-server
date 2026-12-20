package com.thanksletter.storage.rdb.core.guestnote.repository

import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.guestnote.entity.QGuestNoteJpaEntity.guestNoteJpaEntity as g
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : GuestNoteQueryRepository {

    override fun findUnacceptedSeqsExpiredBefore(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return findSeqsExpiredBefore(
            acceptedCondition = g._acceptedAt.isNull,
            expiredBefore = expiredBefore,
            size = size
        )
    }

    override fun findAcceptedSeqsExpiredBefore(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return findSeqsExpiredBefore(
            acceptedCondition = g._acceptedAt.isNotNull,
            expiredBefore = expiredBefore,
            size = size
        )
    }

    override fun findSeqsBySeqs(guestNoteSeqs: List<Long>): List<Long> {
        return queryFactory.select(g.seq)
            .from(g)
            .where(g.seq.`in`(guestNoteSeqs))
            .fetch()
    }

    private fun findSeqsExpiredBefore(
        acceptedCondition: BooleanExpression,
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(g.seq)
            .from(g)
            .where(g.expiresAt.loe(expiredBefore), acceptedCondition)
            .orderBy(g.expiresAt.asc(), g.seq.asc())
            .limit(size.toLong())
            .fetch()
    }
}
