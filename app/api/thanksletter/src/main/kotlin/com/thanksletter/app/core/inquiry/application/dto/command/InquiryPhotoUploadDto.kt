package com.thanksletter.app.core.inquiry.application.dto.command

import java.time.Instant

data class InquiryPhotoUploadDto(
    val fileId: String,
    val objectKey: String,
    val uploadUrl: String,
    val expiresAt: Instant
)
