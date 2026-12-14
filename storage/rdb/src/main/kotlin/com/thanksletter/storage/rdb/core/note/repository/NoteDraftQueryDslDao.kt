package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.QNoteDraftJpaEntity.noteDraftJpaEntity as nd
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteDraftQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NoteDraftQueryRepository {

    override fun findSeqByUserSeqForUpdate(userSeq: Long): Long? {
        return queryFactory.select(nd.seq)
            .from(nd)
            .where(nd.userSeq.eq(userSeq))
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
    }

    override fun findSeqByUserSeqAndDraftIdForUpdate(
        userSeq: Long,
        draftId: String
    ): Long? {
        return queryFactory.select(nd.seq)
            .from(nd)
            .where(nd.userSeq.eq(userSeq), nd.draftId.eq(draftId))
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
    }

    override fun findSeqsSavedBeforeForUpdate(
        savedBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(nd.seq)
            .from(nd)
            .where(nd.savedAt.loe(savedBefore))
            .orderBy(nd.savedAt.asc(), nd.seq.asc())
            .setLockMode(PESSIMISTIC_WRITE)
            .limit(size.toLong())
            .fetch()
    }
}
