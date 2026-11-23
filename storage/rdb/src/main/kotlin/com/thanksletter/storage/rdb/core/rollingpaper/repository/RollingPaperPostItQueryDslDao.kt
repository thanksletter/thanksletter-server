package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItJpaEntity.rollingPaperPostItJpaEntity as rpp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPostItQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperPostItQueryRepository {

    override fun findByPostItId(postItId: String): RollingPaperPostItJpaEntity? {
        val postIt = queryFactory.selectFrom(rpp)
            .where(rpp.id.eq(postItId))
            .fetchOne()
        return postIt
    }
}
