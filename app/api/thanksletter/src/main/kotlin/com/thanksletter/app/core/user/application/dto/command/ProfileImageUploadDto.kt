package com.thanksletter.app.core.user.application.dto.command

import java.time.Instant

data class ProfileImageUploadDto(
    val fileId: String,
    val objectKey: String,
    val uploadUrl: String,
    val expiresAt: Instant
)
