package com.thanksletter.app.core.inquiry.presentation.response

import com.thanksletter.app.core.inquiry.application.dto.command.InquiryPhotoUploadDto
import java.time.Instant

class InquiryPhotoUploadResponse(
    val fileId: String,
    val objectKey: String,
    val uploadUrl: String,
    val expiresAt: Instant
) {

    companion object {
        fun from(upload: InquiryPhotoUploadDto): InquiryPhotoUploadResponse {
            return InquiryPhotoUploadResponse(
                fileId = upload.fileId,
                objectKey = upload.objectKey,
                uploadUrl = upload.uploadUrl,
                expiresAt = upload.expiresAt
            )
        }
    }
}
