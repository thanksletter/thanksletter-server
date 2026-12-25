package com.thanksletter.app.core.image.application.dto.query

import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity

data class ImageUploadDto(
    val fileId: String,
    val objectKey: String,
    val contentType: String,
    val fileSize: Long
) {

    companion object {
        fun from(upload: ImageUploadJpaEntity): ImageUploadDto {
            return ImageUploadDto(
                fileId = upload.fileId,
                objectKey = upload.objectKey,
                contentType = upload.contentType,
                fileSize = upload.fileSize
            )
        }
    }
}
