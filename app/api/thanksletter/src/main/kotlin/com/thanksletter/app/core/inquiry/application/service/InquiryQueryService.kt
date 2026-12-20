package com.thanksletter.app.core.inquiry.application.service

import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.app.core.inquiry.application.dto.InquiryDetailDto
import com.thanksletter.app.core.inquiry.application.dto.InquirySummaryDto
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_NOT_FOUND
import com.thanksletter.app.core.inquiry.exception.InquiryTypeException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.inquiry.repository.InquiryQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class InquiryQueryService(
    private val inquiryQueryRepository: InquiryQueryRepository
) : InquiryQueryUseCase {

    @Transactional(readOnly = true)
    override fun findInquirySummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<InquirySummaryDto> {
        return inquiryQueryRepository.findByUserSeqAndCursor(
            userSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        ).map { InquirySummaryDto.from(inquiry = it) }
    }

    @Transactional(readOnly = true)
    override fun findInquiryDetailByInquirySeq(
        tlUser: ThanksLetterUser,
        inquirySeq: Long
    ): InquiryDetailDto {
        val inquiry = inquiryQueryRepository.findByInquirySeqAndUserSeq(
            inquirySeq = inquirySeq,
            userSeq = tlUser.userSeq
        ) ?: throw InquiryTypeException.from(codeAndMessage = INQUIRY_NOT_FOUND)
        return InquiryDetailDto.from(inquiry = inquiry)
    }
}
