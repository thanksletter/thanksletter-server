package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import org.springframework.stereotype.Repository

@Repository
internal class NoteQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NoteQueryRepository {

    override fun findBySeqs(noteSeqs: List<Long>): List<NoteJpaEntity> {
        return queryFactory.selectFrom(n)
            .where(n.seq.`in`(noteSeqs))
            .fetch()
    }
}
