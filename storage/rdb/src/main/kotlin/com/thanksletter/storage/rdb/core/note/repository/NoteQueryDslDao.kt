package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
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

    override fun findBySeqForUpdate(noteSeq: Long): NoteJpaEntity? {
        return queryFactory.selectFrom(n)
            .where(n.seq.eq(noteSeq))
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
    }
}
