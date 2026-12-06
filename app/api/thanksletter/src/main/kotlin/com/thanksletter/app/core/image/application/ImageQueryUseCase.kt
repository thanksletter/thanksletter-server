package com.thanksletter.app.core.image.application

import com.thanksletter.app.core.image.application.dto.ImageDto
import com.thanksletter.app.core.image.application.dto.ImageUploadDto
import com.thanksletter.domain.image.ImageType

interface ImageQueryUseCase {
    fun findImageUploadsByUserSeqAndFileIds(
        userSeq: Long,
        fileIds: List<String>
    ): List<ImageUploadDto>

    fun findImagesByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): List<ImageDto>
}
