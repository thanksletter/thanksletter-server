package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.PERSONAL
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperQueryRepository {

    override fun findActiveByRollingPaperSeq(rollingPaperSeq: Long): RollingPaperJpaEntity? {
        val rollingPaper = queryFactory.selectFrom(rp)
            .where(
                rp.seq.eq(rollingPaperSeq),
                rp._deleted.isFalse
            )
            .fetchOne()
        return rollingPaper
    }

    override fun existsActivePersonalByUserSeq(userSeq: Long): Boolean {
        val rollingPaperSeq = queryFactory.select(rp.seq)
            .from(rp)
            .where(
                rp.userSeq.eq(userSeq),
                rp.paperType.eq(PERSONAL),
                rp._deleted.isFalse
            )
            .fetchFirst()
        return rollingPaperSeq != null
    }
}
