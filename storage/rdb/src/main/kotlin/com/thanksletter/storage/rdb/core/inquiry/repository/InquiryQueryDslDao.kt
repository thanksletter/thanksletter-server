package com.thanksletter.storage.rdb.core.inquiry.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import com.thanksletter.storage.rdb.core.inquiry.entity.QInquiryJpaEntity.inquiryJpaEntity as iq
import org.springframework.stereotype.Repository

@Repository
internal class InquiryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : InquiryQueryRepository {

    override fun findByUserSeqAndCursor(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<InquiryJpaEntity> {
        return queryFactory.selectFrom(iq)
            .where(
                iq.userSeq.eq(userSeq),
                iq._deleted.isFalse,
                index?.let { iq.seq.lt(it) }
            )
            .orderBy(iq.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findByInquirySeqAndUserSeq(
        inquirySeq: Long,
        userSeq: Long
    ): InquiryJpaEntity? {
        return queryFactory.selectFrom(iq)
            .where(
                iq.seq.eq(inquirySeq),
                iq.userSeq.eq(userSeq),
                iq._deleted.isFalse
            )
            .fetchOne()
    }
}
