package com.thanksletter.app.core.inquiry.application.command

data class InquiryPhotoUploadCommand(
    val contentType: String,
    val fileSize: Long
)
