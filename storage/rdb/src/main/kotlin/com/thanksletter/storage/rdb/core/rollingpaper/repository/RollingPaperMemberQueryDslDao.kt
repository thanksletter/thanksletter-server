package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperMemberJpaEntity.rollingPaperMemberJpaEntity as rpm
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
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

    override fun countActiveByRollingPaperSeq(rollingPaperSeq: Long): Long {
        return queryFactory.select(rpm.count())
            .from(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rollingPaperSeq),
                rpm._deleted.isFalse
            )
            .fetchOne() ?: 0L
    }

    override fun findActiveByRollingPaperSeq(rollingPaperSeq: Long): List<RollingPaperMemberJpaEntity> {
        return queryFactory.selectFrom(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rollingPaperSeq),
                rpm._deleted.isFalse
            )
            .orderBy(rpm.seq.asc())
            .fetch()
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
