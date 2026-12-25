package com.thanksletter.app.core.image.application.dto.command

import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity

data class ImageUploadCleanupDto(
    val imageUploadSeq: Long,
    val objectKey: String
) {

    companion object {
        fun from(upload: ImageUploadJpaEntity): ImageUploadCleanupDto {
            return ImageUploadCleanupDto(
                imageUploadSeq = upload.seq!!,
                objectKey = upload.objectKey
            )
        }
    }
}
