package com.thanksletter.app.core.image.application

import com.thanksletter.app.core.image.application.dto.query.ImageUploadDto
import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity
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
    ): List<ImageJpaEntity>

    fun findImagesByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): Map<Long, List<ImageJpaEntity>>

    fun findUnattachedImageUploadSeqs(
        afterSeq: Long,
        createdBefore: Instant,
        size: Int
    ): List<Long>
}
