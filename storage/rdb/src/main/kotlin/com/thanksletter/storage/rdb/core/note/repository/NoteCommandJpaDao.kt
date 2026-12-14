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
}
