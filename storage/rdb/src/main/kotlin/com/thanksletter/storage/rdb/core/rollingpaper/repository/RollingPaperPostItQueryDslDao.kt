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
        return queryFactory.selectFrom(rpp)
            .where(rpp.postItId.eq(postItId))
            .fetchOne()
    }

    override fun findVisibleByRollingPaperSeq(rollingPaperSeq: Long): List<RollingPaperPostItJpaEntity> {
        return queryFactory.selectFrom(rpp)
            .where(
                rpp.rollingPaperSeq.eq(rollingPaperSeq),
                rpp._deleted.isFalse,
                rpp.hiddenAt.isNull
            )
            .orderBy(rpp.seq.asc())
            .fetch()
    }

    override fun existsActiveByRollingPaperSeqAndAuthorUserSeq(
        rollingPaperSeq: Long,
        authorUserSeq: Long
    ): Boolean {
        return queryFactory.selectOne()
            .from(rpp)
            .where(
                rpp.rollingPaperSeq.eq(rollingPaperSeq),
                rpp.authorUserSeq.eq(authorUserSeq),
                rpp._deleted.isFalse
            )
            .fetchFirst() != null
    }
}
