package com.thanksletter.app.core.inquiry.application

import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity

interface InquiryQueryUseCase {
    fun findInquirySummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<InquiryJpaEntity>

    fun findInquiryDetailByInquirySeq(
        tlUser: ThanksLetterUser,
        inquirySeq: Long
    ): InquiryJpaEntity
}
