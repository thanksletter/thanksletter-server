package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItJpaEntity.rollingPaperPostItJpaEntity as rpp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPostItQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperPostItQueryRepository {

    override fun findByPostItId(postItId: String): RollingPaperPostItJpaEntity? {
        val postIt = queryFactory.selectFrom(rpp)
            .where(rpp.postItId.eq(postItId))
            .fetchOne()
        return postIt
    }

    override fun findByPostItIdForUpdate(postItId: String): RollingPaperPostItJpaEntity? {
        val postIt = queryFactory.selectFrom(rpp)
            .where(rpp.postItId.eq(postItId))
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
        return postIt
    }

    override fun findVisibleByRollingPaperSeq(rollingPaperSeq: Long): List<RollingPaperPostItJpaEntity> {
        val postIts = queryFactory.selectFrom(rpp)
            .where(
                rpp.rollingPaperSeq.eq(rollingPaperSeq),
                rpp._deleted.isFalse,
                rpp.hiddenAt.isNull
            )
            .orderBy(rpp.seq.asc())
            .fetch()
        return postIts
    }
}
