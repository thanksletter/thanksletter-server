package com.thanksletter.app.core.inquiry.presentation.response

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC

class InquiryAnswerResponse(
    val content: String,
    val answeredAt: Instant
) {

    companion object {
        fun of(
            content: String,
            answeredAt: LocalDateTime
        ): InquiryAnswerResponse {
            return InquiryAnswerResponse(
                content = content,
                answeredAt = answeredAt.toInstant(UTC)
            )
        }
    }
}
