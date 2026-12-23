package com.thanksletter.storage.rdb.core.guestnote.repository

import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import com.thanksletter.storage.rdb.core.guestnote.entity.QGuestNoteJpaEntity.guestNoteJpaEntity as g
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : GuestNoteQueryRepository {

    override fun findBySenderUserSeqAndDraftId(
        senderUserSeq: Long,
        draftId: String
    ): GuestNoteJpaEntity? {
        return queryFactory.selectFrom(g)
            .where(
                g.senderUserSeq.eq(senderUserSeq),
                g.draftId.eq(draftId),
                g._deleted.isFalse
            )
            .fetchOne()
    }

    override fun existsByGuestNoteSeqAndPasswordHash(
        guestNoteSeq: Long,
        passwordHash: String?
    ): Boolean {
        return queryFactory.selectOne()
            .from(g)
            .where(
                g.seq.eq(guestNoteSeq),
                equalsPasswordHash(passwordHash = passwordHash),
                g._deleted.isFalse
            )
            .fetchFirst() != null
    }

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

    private fun equalsPasswordHash(passwordHash: String?): BooleanExpression {
        if (passwordHash == null) {
            return g.passwordHash.isNull
        }
        return g.passwordHash.eq(passwordHash)
    }
}
