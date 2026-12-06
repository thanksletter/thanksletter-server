package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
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

    override fun findReportTargetForUpdate(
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
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
    }

    override fun findSeqsTrashedBefore(
        trashedBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .where(
                n._recipientTrashedAt.loe(trashedBefore),
                n._recipientDeletedAt.isNull
            )
            .orderBy(n._recipientTrashedAt.asc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findSeqsCreatedBefore(
        createdBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .where(n._createdAt.loe(createdBefore))
            .orderBy(n._createdAt.asc())
            .limit(size.toLong())
            .fetch()
    }
}
