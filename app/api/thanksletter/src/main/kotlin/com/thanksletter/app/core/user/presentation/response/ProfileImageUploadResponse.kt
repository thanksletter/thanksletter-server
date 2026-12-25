package com.thanksletter.app.core.user.presentation.response

import com.thanksletter.app.core.user.application.dto.command.ProfileImageUploadDto
import java.time.Instant

class ProfileImageUploadResponse(
    val fileId: String,
    val objectKey: String,
    val uploadUrl: String,
    val expiresAt: Instant
) {

    companion object {
        fun from(upload: ProfileImageUploadDto): ProfileImageUploadResponse {
            return ProfileImageUploadResponse(
                fileId = upload.fileId,
                objectKey = upload.objectKey,
                uploadUrl = upload.uploadUrl,
                expiresAt = upload.expiresAt
            )
        }
    }
}
