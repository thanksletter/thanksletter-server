package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.domain.note.NoteReportStatus.RECEIVED
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import com.thanksletter.storage.rdb.core.note.entity.QNoteReportJpaEntity.noteReportJpaEntity as nr
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NoteQueryRepository {

    override fun existsBySenderUserSeqAndDraftId(
        senderUserSeq: Long,
        draftId: String
    ): Boolean {
        return queryFactory.selectOne()
            .from(n)
            .where(n.senderUserSeq.eq(senderUserSeq), n.draftId.eq(draftId))
            .fetchFirst() != null
    }

    override fun findReportTarget(
        noteSeq: Long,
        recipientUserSeq: Long
    ): NoteJpaEntity? {
        val blockedSender = JPAExpressions.selectOne()
            .from(ub)
            .where(
                ub.blockerUserSeq.eq(recipientUserSeq),
                ub.blockedUserSeq.eq(n.senderUserSeq),
                ub._deleted.isFalse
            )
        return queryFactory.selectFrom(n)
            .where(
                n.seq.eq(noteSeq),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientDeletedAt.isNull,
                blockedSender.notExists()
            )
            .fetchOne()
    }

    override fun findSeqsTrashedBefore(
        trashedBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .where(
                n._deleted.isFalse,
                n._reportedAt.isNull,
                n._recipientTrashedAt.loe(trashedBefore),
                n._recipientDeletedAt.isNull
            )
            .orderBy(n._recipientTrashedAt.asc(), n.seq.asc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findSeqsSenderTrashedBefore(
        trashedBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .where(
                n._deleted.isFalse,
                n._senderTrashedAt.loe(trashedBefore),
                n._senderDeletedAt.isNull
            )
            .orderBy(n._senderTrashedAt.asc(), n.seq.asc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findUnreportedSeqsCreatedBefore(
        createdBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .where(n._createdAt.loe(createdBefore), n._reportedAt.isNull, pendingReport().not())
            .orderBy(n._createdAt.asc(), n.seq.asc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findReportResolvedSeqsCreatedBefore(
        createdBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .where(n._createdAt.loe(createdBefore), n._reportedAt.isNotNull, pendingReport().not())
            .orderBy(n._createdAt.asc(), n.seq.asc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findSeqsBySeqs(noteSeqs: List<Long>): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .where(n.seq.`in`(noteSeqs))
            .fetch()
    }

    private fun pendingReport(): BooleanExpression {
        return JPAExpressions.selectOne()
            .from(nr)
            .where(nr.noteSeq.eq(n.seq), nr.status.eq(RECEIVED), nr._deleted.isFalse)
            .exists()
    }
}
