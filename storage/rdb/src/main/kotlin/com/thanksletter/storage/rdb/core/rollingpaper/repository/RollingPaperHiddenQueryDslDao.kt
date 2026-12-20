package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperHiddenJpaEntity.rollingPaperHiddenJpaEntity as rph
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperHiddenJpaEntity
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperHiddenQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperHiddenQueryRepository {

    override fun findByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): RollingPaperHiddenJpaEntity? {
        return queryFactory.selectFrom(rph)
            .where(
                rph.rollingPaperSeq.eq(rollingPaperSeq),
                rph.userSeq.eq(userSeq)
            )
            .fetchOne()
    }
}
