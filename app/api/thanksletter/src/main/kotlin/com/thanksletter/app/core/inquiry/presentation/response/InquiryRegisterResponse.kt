package com.thanksletter.app.core.inquiry.presentation.response

class InquiryRegisterResponse(
    val inquirySeq: Long
) {

    companion object {
        fun from(inquirySeq: Long): InquiryRegisterResponse {
            return InquiryRegisterResponse(inquirySeq = inquirySeq)
        }
    }
}
