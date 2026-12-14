package com.thanksletter.app.core.image.application.dto

import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity

data class ImageDto(
    val fileId: String,
    val objectKey: String
) {

    companion object {
        fun from(image: ImageJpaEntity): ImageDto {
            return ImageDto(
                fileId = image.fileId,
                objectKey = image.objectKey
            )
        }
    }
}
