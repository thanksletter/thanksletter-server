package com.thanksletter.app.core.inquiry.presentation.response

import com.thanksletter.domain.inquiry.InquiryType
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import java.time.Instant
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS

class InquirySummaryResponse(
    val inquirySeq: Long,
    val type: InquiryType,
    val title: String,
    val answered: Boolean,
    val createdAt: Instant,
    val answeredAt: Instant?
) {

    companion object {
        fun from(inquiry: InquiryJpaEntity): InquirySummaryResponse {
            return InquirySummaryResponse(
                inquirySeq = inquiry.seq!!,
                type = inquiry.inquiryType,
                title = inquiry.title,
                answered = inquiry.answeredAt != null,
                createdAt = inquiry.createdAt!!.truncatedTo(SECONDS).toInstant(UTC),
                answeredAt = inquiry.answeredAt?.toInstant(UTC)
            )
        }
    }
}
