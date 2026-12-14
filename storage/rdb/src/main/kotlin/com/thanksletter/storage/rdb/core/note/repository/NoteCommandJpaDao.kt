package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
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

    override fun markReadByNoteSeq(
        noteSeq: Long,
        readAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._readAt, readAt)
            .where(
                n.seq.eq(noteSeq),
                n._readAt.isNull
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
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.isNull
            )
            .execute()
    }

    override fun restoreFromTrashByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .setNull(n._recipientTrashedAt)
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.gt(trashedAfter)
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
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.gt(trashedAfter),
                n._recipientDeletedAt.isNull
            )
            .execute()
    }

    override fun deleteTrashByRecipientUserSeq(
        recipientUserSeq: Long,
        deletedAt: LocalDateTime
    ): Long {
        return queryFactory.update(n)
            .set(n._recipientDeletedAt, deletedAt)
            .where(
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.isNotNull,
                n._recipientDeletedAt.isNull
            )
            .execute()
    }
}
