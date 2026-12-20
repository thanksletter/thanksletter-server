package com.thanksletter.app.core.inquiry.presentation.request

import com.thanksletter.domain.inquiry.InquiryType

data class InquiryRegisterRequest(
    val type: InquiryType?,
    val title: String?,
    val content: String?,
    val fileIds: List<String>?
)
