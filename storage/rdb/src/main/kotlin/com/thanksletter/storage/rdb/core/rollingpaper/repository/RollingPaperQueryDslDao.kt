package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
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

    override fun findActiveByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity? {
        val rollingPaper = queryFactory.selectFrom(rp)
            .where(
                rp.rollingPaperId.eq(rollingPaperId),
                rp._deleted.isFalse
            )
            .fetchOne()
        return rollingPaper
    }

    override fun findByRollingPaperIdForUpdate(rollingPaperId: String): RollingPaperJpaEntity? {
        val rollingPaper = queryFactory.selectFrom(rp)
            .where(rp.rollingPaperId.eq(rollingPaperId))
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
        return rollingPaper
    }
}
