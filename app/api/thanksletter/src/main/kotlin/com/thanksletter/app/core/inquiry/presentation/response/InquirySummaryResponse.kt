package com.thanksletter.app.core.inquiry.presentation.response

import com.thanksletter.app.core.inquiry.application.dto.InquirySummaryDto
import com.thanksletter.domain.inquiry.InquiryType
import java.time.Instant
import java.time.ZoneOffset.UTC

class InquirySummaryResponse(
    val inquirySeq: Long,
    val type: InquiryType,
    val title: String,
    val answered: Boolean,
    val createdAt: Instant,
    val answeredAt: Instant?
) {

    companion object {
        fun from(inquiry: InquirySummaryDto): InquirySummaryResponse {
            return InquirySummaryResponse(
                inquirySeq = inquiry.inquirySeq,
                type = inquiry.type,
                title = inquiry.title,
                answered = inquiry.answeredAt != null,
                createdAt = inquiry.createdAt.toInstant(UTC),
                answeredAt = inquiry.answeredAt?.toInstant(UTC)
            )
        }
    }
}
