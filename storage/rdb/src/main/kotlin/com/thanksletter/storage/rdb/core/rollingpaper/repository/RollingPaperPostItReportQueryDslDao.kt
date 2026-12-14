package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItReportJpaEntity.rollingPaperPostItReportJpaEntity as rppr
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPostItReportQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperPostItReportQueryRepository {

    override fun existsByRollingPaperPostItSeqAndReporterUserSeq(
        rollingPaperPostItSeq: Long,
        reporterUserSeq: Long
    ): Boolean {
        val reportSeq = queryFactory.select(rppr.seq)
            .from(rppr)
            .where(
                rppr.rollingPaperPostItSeq.eq(rollingPaperPostItSeq),
                rppr.reporterUserSeq.eq(reporterUserSeq)
            )
            .fetchFirst()
        return reportSeq != null
    }
}
