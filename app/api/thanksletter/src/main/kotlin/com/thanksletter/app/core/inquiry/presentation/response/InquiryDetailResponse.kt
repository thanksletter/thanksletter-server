package com.thanksletter.app.core.inquiry.presentation.response

import com.thanksletter.app.core.inquiry.application.dto.query.InquiryDetailResultDto
import com.thanksletter.domain.inquiry.InquiryType
import java.time.Instant
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS

class InquiryDetailResponse(
    val inquirySeq: Long,
    val type: InquiryType,
    val title: String,
    val content: String,
    val photos: List<InquiryPhotoResponse>,
    val createdAt: Instant,
    val answer: InquiryAnswerResponse?
) {

    companion object {
        fun from(result: InquiryDetailResultDto): InquiryDetailResponse {
            val inquiry = result.inquiry
            val answerContent = inquiry.answerContent
            val answeredAt = inquiry.answeredAt
            val answer = if (answerContent != null && answeredAt != null) {
                InquiryAnswerResponse.of(
                    content = answerContent,
                    answeredAt = answeredAt
                )
            } else {
                null
            }
            return InquiryDetailResponse(
                inquirySeq = inquiry.seq!!,
                type = inquiry.inquiryType,
                title = inquiry.title,
                content = inquiry.content,
                photos = result.photos.map { InquiryPhotoResponse.from(photo = it) },
                createdAt = inquiry.createdAt!!.truncatedTo(SECONDS).toInstant(UTC),
                answer = answer
            )
        }
    }
}
