package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperAnonymousParticipantJpaEntity.rollingPaperAnonymousParticipantJpaEntity as rpap
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperAnonymousParticipantQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperAnonymousParticipantQueryRepository {

    override fun existsActiveByRollingPaperSeqAndAnonymousKeyHash(
        rollingPaperSeq: Long,
        anonymousKeyHash: String
    ): Boolean {
        val anonymousParticipantSeq = queryFactory.select(rpap.seq)
            .from(rpap)
            .where(
                rpap.rollingPaperSeq.eq(rollingPaperSeq),
                rpap.anonymousKeyHash.eq(anonymousKeyHash),
                rpap._deleted.isFalse
            )
            .fetchFirst()
        return anonymousParticipantSeq != null
    }
}
