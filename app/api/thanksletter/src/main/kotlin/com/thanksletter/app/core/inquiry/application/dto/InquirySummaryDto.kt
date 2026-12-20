package com.thanksletter.app.core.inquiry.application.dto

import com.thanksletter.domain.inquiry.InquiryType
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit.SECONDS

data class InquirySummaryDto(
    val inquirySeq: Long,
    val type: InquiryType,
    val title: String,
    val createdAt: LocalDateTime,
    val answeredAt: LocalDateTime?
) {

    companion object {
        fun from(inquiry: InquiryJpaEntity): InquirySummaryDto {
            return InquirySummaryDto(
                inquirySeq = inquiry.seq!!,
                type = inquiry.inquiryType,
                title = inquiry.title,
                createdAt = inquiry.createdAt!!.truncatedTo(SECONDS),
                answeredAt = inquiry.answeredAt
            )
        }
    }
}
