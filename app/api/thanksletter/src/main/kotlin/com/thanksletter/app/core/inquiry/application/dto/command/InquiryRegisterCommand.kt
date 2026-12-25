package com.thanksletter.app.core.inquiry.application.dto.command

import com.thanksletter.domain.inquiry.InquiryType

data class InquiryRegisterCommand(
    val type: InquiryType,
    val title: String,
    val content: String,
    val fileIds: List<String>
)
