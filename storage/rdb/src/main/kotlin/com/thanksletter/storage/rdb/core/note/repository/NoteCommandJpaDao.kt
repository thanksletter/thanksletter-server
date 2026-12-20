package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import jakarta.persistence.EntityManager
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : NoteCommandRepository {

    override fun save(note: NoteJpaEntity): NoteJpaEntity {
        entityManager.persist(note)
        return note
    }

    override fun changeCreatedAtByNoteSeq(
        noteSeq: Long,
        createdAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._createdAt, createdAt)
            .where(n.seq.eq(noteSeq))
            .execute()
    }

    override fun markReadByNoteSeq(
        noteSeq: Long,
        readAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._readAt, readAt)
            .set(n._lastModifiedAt, readAt)
            .where(
                n.seq.eq(noteSeq),
                n._readAt.isNull
            )
            .execute()
    }

    override fun markUnreadByNoteSeq(
        noteSeq: Long,
        unreadAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .setNull(n._readAt)
            .set(n._lastModifiedAt, unreadAt)
            .where(
                n.seq.eq(noteSeq),
                n._readAt.isNotNull
            )
            .execute()
    }

    override fun moveToTrashByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._recipientTrashedAt, trashedAt)
            .set(n._lastModifiedAt, trashedAt)
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.isNull,
                n._reportedAt.isNull
            )
            .execute()
    }

    override fun restoreFromTrashByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        restoredAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .setNull(n._recipientTrashedAt)
            .set(n._lastModifiedAt, restoredAt)
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.gt(trashedAfter),
                n._reportedAt.isNull
            )
            .execute()
    }

    override fun deleteTrashByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._recipientDeletedAt, deletedAt)
            .set(n._lastModifiedAt, deletedAt)
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.gt(trashedAfter),
                n._recipientDeletedAt.isNull,
                n._reportedAt.isNull
            )
            .execute()
    }

    override fun deleteTrashByRecipientUserSeq(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._recipientDeletedAt, deletedAt)
            .set(n._lastModifiedAt, deletedAt)
            .where(
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.gt(trashedAfter),
                n._recipientDeletedAt.isNull,
                n._reportedAt.isNull,
                n.senderUserSeq.notIn(
                    JPAExpressions.select(ub.blockedUserSeq)
                        .from(ub)
                        .where(
                            ub.blockerUserSeq.eq(recipientUserSeq),
                            ub._deleted.isFalse
                        )
                )
            )
            .execute()
    }

    override fun updateRecipientDeletedAtBySeqs(
        noteSeqs: List<Long>,
        trashedBefore: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._recipientDeletedAt, deletedAt)
            .set(n._lastModifiedAt, deletedAt)
            .where(
                n.seq.`in`(noteSeqs),
                n._deleted.isFalse,
                n._reportedAt.isNull,
                n._recipientTrashedAt.loe(trashedBefore),
                n._recipientDeletedAt.isNull
            )
            .execute()
    }

    override fun moveToTrashByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._senderTrashedAt, trashedAt)
            .set(n._lastModifiedAt, trashedAt)
            .where(
                n.seq.`in`(noteSeqs),
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.isNull
            )
            .execute()
    }

    override fun restoreFromTrashByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        restoredAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .setNull(n._senderTrashedAt)
            .set(n._lastModifiedAt, restoredAt)
            .where(
                n.seq.`in`(noteSeqs),
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.gt(trashedAfter),
                n._senderDeletedAt.isNull
            )
            .execute()
    }

    override fun deleteTrashByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._senderDeletedAt, deletedAt)
            .set(n._lastModifiedAt, deletedAt)
            .where(
                n.seq.`in`(noteSeqs),
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.gt(trashedAfter),
                n._senderDeletedAt.isNull
            )
            .execute()
    }

    override fun deleteTrashBySenderUserSeq(
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._senderDeletedAt, deletedAt)
            .set(n._lastModifiedAt, deletedAt)
            .where(
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.gt(trashedAfter),
                n._senderDeletedAt.isNull,
                n.recipientUserSeq.notIn(
                    JPAExpressions.select(ub.blockedUserSeq)
                        .from(ub)
                        .where(
                            ub.blockerUserSeq.eq(senderUserSeq),
                            ub._deleted.isFalse
                        )
                )
            )
            .execute()
    }

    override fun updateSenderDeletedAtBySeqs(
        noteSeqs: List<Long>,
        trashedBefore: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._senderDeletedAt, deletedAt)
            .set(n._lastModifiedAt, deletedAt)
            .where(
                n.seq.`in`(noteSeqs),
                n._deleted.isFalse,
                n._senderTrashedAt.loe(trashedBefore),
                n._senderDeletedAt.isNull
            )
            .execute()
    }

    override fun reportByNoteSeqAndRecipientUserSeq(
        noteSeq: Long,
        recipientUserSeq: Long,
        reportedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._reportedAt, reportedAt)
            .set(n._lastModifiedAt, reportedAt)
            .where(
                n.seq.eq(noteSeq),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientDeletedAt.isNull,
                n._reportedAt.isNull
            )
            .execute()
    }

    override fun deleteBySeqs(noteSeqs: List<Long>): Long {
        return queryFactory.delete(n)
            .where(n.seq.`in`(noteSeqs))
            .execute()
    }

    override fun deleteUnreportedBySeqs(noteSeqs: List<Long>): Long {
        return queryFactory.delete(n)
            .where(n.seq.`in`(noteSeqs), n._reportedAt.isNull)
            .execute()
    }
}
