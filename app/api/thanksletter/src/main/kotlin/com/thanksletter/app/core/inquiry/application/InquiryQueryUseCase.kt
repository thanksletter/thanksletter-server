package com.thanksletter.app.core.inquiry.application

import com.thanksletter.app.core.inquiry.application.dto.InquiryDetailDto
import com.thanksletter.app.core.inquiry.application.dto.InquirySummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface InquiryQueryUseCase {
    fun findInquirySummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<InquirySummaryDto>

    fun findInquiryDetailByInquirySeq(
        tlUser: ThanksLetterUser,
        inquirySeq: Long
    ): InquiryDetailDto
}
