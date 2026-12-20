package com.thanksletter.app.core.inquiry.application.dto

import com.thanksletter.domain.inquiry.InquiryType
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit.SECONDS

data class InquiryDetailDto(
    val inquirySeq: Long,
    val type: InquiryType,
    val title: String,
    val content: String,
    val createdAt: LocalDateTime,
    val answerContent: String?,
    val answeredAt: LocalDateTime?
) {

    companion object {
        fun from(inquiry: InquiryJpaEntity): InquiryDetailDto {
            return InquiryDetailDto(
                inquirySeq = inquiry.seq!!,
                type = inquiry.inquiryType,
                title = inquiry.title,
                content = inquiry.content,
                createdAt = inquiry.createdAt!!.truncatedTo(SECONDS),
                answerContent = inquiry.answerContent,
                answeredAt = inquiry.answeredAt
            )
        }
    }
}
