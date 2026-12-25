package com.thanksletter.app.core.image.application

import com.thanksletter.app.core.image.application.dto.query.ImageUploadDto
import java.time.Duration

interface ImageFileStorageUseCase {
    fun createUploadUrl(
        upload: ImageUploadDto,
        expiration: Duration
    ): String

    fun createViewUrl(
        objectKey: String,
        expiration: Duration
    ): String

    fun validateUploaded(uploads: List<ImageUploadDto>)

    fun deleteFiles(objectKeys: List<String>): Set<String>
}
