package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.QNoteDraftJpaEntity.noteDraftJpaEntity as nd
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteDraftQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NoteDraftQueryRepository {

    override fun countByUserSeqAndSavedAfter(
        userSeq: Long,
        savedAfter: LocalDateTime
    ): Long {
        return queryFactory.select(nd.seq.count())
            .from(nd)
            .where(
                nd.userSeq.eq(userSeq),
                nd.savedAt.gt(savedAfter)
            )
            .fetchOne()!!
    }

    override fun existsByUserSeqAndDraftIdAndSavedAfter(
        userSeq: Long,
        draftId: String,
        savedAfter: LocalDateTime
    ): Boolean {
        val found = queryFactory.selectOne()
            .from(nd)
            .where(
                nd.userSeq.eq(userSeq),
                nd.draftId.eq(draftId),
                nd.savedAt.gt(savedAfter)
            )
            .fetchFirst()
        return found != null
    }

    override fun findSeqByUserSeqAndDraftId(
        userSeq: Long,
        draftId: String
    ): Long? {
        return queryFactory.select(nd.seq)
            .from(nd)
            .where(nd.userSeq.eq(userSeq), nd.draftId.eq(draftId))
            .fetchOne()
    }

    override fun findSeqsSavedBefore(
        savedBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        return queryFactory.select(nd.seq)
            .from(nd)
            .where(nd.savedAt.loe(savedBefore))
            .orderBy(nd.savedAt.asc(), nd.seq.asc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findSeqsBySeqs(noteDraftSeqs: List<Long>): List<Long> {
        return queryFactory.select(nd.seq)
            .from(nd)
            .where(nd.seq.`in`(noteDraftSeqs))
            .fetch()
    }
}
