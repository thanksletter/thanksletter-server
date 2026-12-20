package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPasswordFailureJpaEntity.rollingPaperPasswordFailureJpaEntity as rppf
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPasswordFailureQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperPasswordFailureQueryRepository {

    override fun findLockedUntilByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): LocalDateTime? {
        return queryFactory.select(rppf._lockedUntil)
            .from(rppf)
            .where(
                rppf.rollingPaperSeq.eq(rollingPaperSeq),
                rppf.userSeq.eq(userSeq)
            )
            .fetchOne()
    }
}
