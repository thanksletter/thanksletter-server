package com.thanksletter.app.core.rollingpaper.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperPostItSummaryDto
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItJpaEntity.rollingPaperPostItJpaEntity as rpp
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPostItSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperPostItSummaryQueryRepository {

    override fun findVisibleByRollingPaperSeqs(rollingPaperSeqs: Collection<Long>): List<RollingPaperPostItSummaryDto> {
        if (rollingPaperSeqs.isEmpty()) {
            return emptyList()
        }
        return queryFactory.select(
            Projections.constructor(
                RollingPaperPostItSummaryDto::class.java,
                rpp.rollingPaperSeq,
                rpp.postItId,
                rpp.authorUserSeq,
                rpp.authorName,
                rpp._colorCode
            )
        )
            .from(rpp)
            .where(
                rpp.rollingPaperSeq.`in`(rollingPaperSeqs),
                rpp._deleted.isFalse,
                rpp.hiddenAt.isNull
            )
            .orderBy(rpp.seq.asc())
            .fetch()
    }
}
