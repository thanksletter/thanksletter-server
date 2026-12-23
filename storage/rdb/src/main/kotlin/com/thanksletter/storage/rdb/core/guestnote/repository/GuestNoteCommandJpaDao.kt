package com.thanksletter.storage.rdb.core.guestnote.repository

import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import com.thanksletter.storage.rdb.core.guestnote.entity.QGuestNoteJpaEntity.guestNoteJpaEntity as g
import jakarta.persistence.EntityManager
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : GuestNoteCommandRepository {

    override fun save(guestNote: GuestNoteJpaEntity): GuestNoteJpaEntity {
        entityManager.persist(guestNote)
        return guestNote
    }

    override fun changeUnacceptedByGuestNoteSeq(
        guestNoteSeq: Long,
        content: String,
        signature: String,
        passwordHash: String?,
        changedAt: LocalDateTime
    ): Long {
        return queryFactory.update(g)
            .set(g.content, content)
            .set(g.signature, signature)
            .set(g.passwordHash, passwordHash)
            .set(g._failedAttemptCount, 0)
            .setNull(g._lockedUntil)
            .set(g._lastModifiedAt, changedAt)
            .where(
                g.seq.eq(guestNoteSeq),
                g._deleted.isFalse,
                g._acceptedUserSeq.isNull
            )
            .execute()
    }

    override fun increaseFailedAttemptCountByGuestNoteSeq(
        guestNoteSeq: Long,
        failedAt: LocalDateTime
    ): Long {
        return queryFactory.update(g)
            .set(g._failedAttemptCount, g._failedAttemptCount.add(1))
            .set(g._lastModifiedAt, failedAt)
            .where(
                g.seq.eq(guestNoteSeq),
                g._deleted.isFalse,
                g._lockedUntil.isNull.or(g._lockedUntil.loe(failedAt))
            )
            .execute()
    }

    override fun lockByGuestNoteSeqAndMaxFailedAttempts(
        guestNoteSeq: Long,
        maxFailedAttempts: Int,
        lockedUntil: LocalDateTime,
        lockedAt: LocalDateTime
    ): Long {
        return queryFactory.update(g)
            .set(g._lockedUntil, lockedUntil)
            .set(g._failedAttemptCount, 0)
            .set(g._lastModifiedAt, lockedAt)
            .where(
                g.seq.eq(guestNoteSeq),
                g._deleted.isFalse,
                g._failedAttemptCount.goe(maxFailedAttempts)
            )
            .execute()
    }

    override fun resetFailedAttemptCountByGuestNoteSeq(
        guestNoteSeq: Long,
        resetAt: LocalDateTime
    ): Long {
        return queryFactory.update(g)
            .set(g._failedAttemptCount, 0)
            .set(g._lastModifiedAt, resetAt)
            .where(
                g.seq.eq(guestNoteSeq),
                g._deleted.isFalse,
                g._failedAttemptCount.gt(0)
            )
            .execute()
    }

    override fun claimByGuestNoteSeqAndPasswordHash(
        guestNoteSeq: Long,
        acceptedUserSeq: Long,
        passwordHash: String?,
        acceptedAt: LocalDateTime
    ): Long {
        return queryFactory.update(g)
            .set(g._acceptedUserSeq, acceptedUserSeq)
            .set(g._acceptedAt, acceptedAt)
            .set(g._lastModifiedAt, acceptedAt)
            .where(
                g.seq.eq(guestNoteSeq),
                g._deleted.isFalse,
                equalsPasswordHash(passwordHash = passwordHash),
                g._acceptedUserSeq.isNull
            )
            .execute()
    }

    override fun markAcceptedNoteByGuestNoteSeqAndAcceptedUserSeq(
        guestNoteSeq: Long,
        acceptedUserSeq: Long,
        acceptedNoteSeq: Long
    ): Long {
        return queryFactory.update(g)
            .set(g._acceptedNoteSeq, acceptedNoteSeq)
            .where(
                g.seq.eq(guestNoteSeq),
                g._deleted.isFalse,
                g._acceptedUserSeq.eq(acceptedUserSeq),
                g._acceptedNoteSeq.isNull
            )
            .execute()
    }

    override fun deleteUnacceptedByGuestNoteSeqAndSenderUserSeq(
        guestNoteSeq: Long,
        senderUserSeq: Long
    ): Long {
        return queryFactory.delete(g)
            .where(
                g.seq.eq(guestNoteSeq),
                g.senderUserSeq.eq(senderUserSeq),
                g._deleted.isFalse,
                g._acceptedUserSeq.isNull
            )
            .execute()
    }

    override fun deleteBySeqs(guestNoteSeqs: List<Long>): Long {
        return queryFactory.delete(g)
            .where(g.seq.`in`(guestNoteSeqs))
            .execute()
    }

    override fun deleteUnacceptedBySeqsAndExpiredBefore(
        guestNoteSeqs: List<Long>,
        expiredBefore: LocalDateTime
    ): Long {
        return queryFactory.delete(g)
            .where(
                g.seq.`in`(guestNoteSeqs),
                g._acceptedAt.isNull,
                g.expiresAt.loe(expiredBefore)
            )
            .execute()
    }

    private fun equalsPasswordHash(passwordHash: String?): BooleanExpression {
        if (passwordHash == null) {
            return g.passwordHash.isNull
        }
        return g.passwordHash.eq(passwordHash)
    }
}
