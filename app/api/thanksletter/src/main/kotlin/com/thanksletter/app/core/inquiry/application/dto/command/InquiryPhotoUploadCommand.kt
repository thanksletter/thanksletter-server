package com.thanksletter.app.core.inquiry.application.dto.command

data class InquiryPhotoUploadCommand(
    val contentType: String,
    val fileSize: Long
)
