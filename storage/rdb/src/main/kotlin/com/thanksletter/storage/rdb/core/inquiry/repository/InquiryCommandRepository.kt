package com.thanksletter.storage.rdb.core.inquiry.repository

import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity

interface InquiryCommandRepository {
    fun save(inquiry: InquiryJpaEntity): InquiryJpaEntity
}
