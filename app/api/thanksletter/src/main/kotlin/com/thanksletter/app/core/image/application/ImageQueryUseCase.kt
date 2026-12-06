package com.thanksletter.app.core.image.application

import com.thanksletter.app.core.image.application.dto.ImageDto
import com.thanksletter.app.core.image.application.dto.ImageUploadCleanupDto
import com.thanksletter.app.core.image.application.dto.ImageUploadDto
import com.thanksletter.domain.image.ImageType
import java.time.Instant

interface ImageQueryUseCase {
    fun findUploadsToValidate(
        userSeq: Long,
        fileIds: List<String>,
        reuseDraftPhotos: Boolean
    ): List<ImageUploadDto>

    fun findImagesByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): List<ImageDto>

    fun findUnattachedImageUploads(
        createdBefore: Instant,
        size: Int
    ): List<ImageUploadCleanupDto>
}
