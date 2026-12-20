package com.thanksletter.storage.rdb.core.inquiry.repository

import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity

interface InquiryQueryRepository {
    fun findByUserSeqAndCursor(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<InquiryJpaEntity>

    fun findByInquirySeqAndUserSeq(
        inquirySeq: Long,
        userSeq: Long
    ): InquiryJpaEntity?
}
