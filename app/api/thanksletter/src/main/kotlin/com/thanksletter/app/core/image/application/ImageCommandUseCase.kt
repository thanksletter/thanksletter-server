package com.thanksletter.app.core.image.application

import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCleanupDto
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.domain.image.ImageType

interface ImageCommandUseCase {
    fun createImageUploads(
        userSeq: Long,
        commands: List<ImageUploadCreateCommand>
    )

    fun attachImages(
        userSeq: Long,
        command: ImageAttachCommand
    )

    fun deleteImagesByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    )

    fun deleteImagesByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    )

    fun changeImageTargetByImageTypeAndTargetSeq(
        fromImageType: ImageType,
        fromTargetSeq: Long,
        toImageType: ImageType,
        toTargetSeq: Long
    )

    fun claimUnattachedImageUploads(imageUploadSeqs: List<Long>): List<ImageUploadCleanupDto>

    fun deleteImageUploadsBySeqs(imageUploadSeqs: List<Long>): Long
}
