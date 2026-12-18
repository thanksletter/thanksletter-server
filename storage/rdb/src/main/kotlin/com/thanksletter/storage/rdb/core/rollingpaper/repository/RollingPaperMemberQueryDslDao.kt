package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperMemberJpaEntity.rollingPaperMemberJpaEntity as rpm
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperMemberQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperMemberQueryRepository {

    override fun existsActiveByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): Boolean {
        val memberSeq = queryFactory.select(rpm.seq)
            .from(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rollingPaperSeq),
                rpm.userSeq.eq(userSeq),
                rpm._deleted.isFalse
            )
            .fetchFirst()
        return memberSeq != null
    }

    override fun findActiveByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): RollingPaperMemberJpaEntity? {
        return queryFactory.selectFrom(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rollingPaperSeq),
                rpm.userSeq.eq(userSeq),
                rpm._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): RollingPaperMemberJpaEntity? {
        return queryFactory.selectFrom(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rollingPaperSeq),
                rpm.userSeq.eq(userSeq)
            )
            .fetchOne()
    }
}
