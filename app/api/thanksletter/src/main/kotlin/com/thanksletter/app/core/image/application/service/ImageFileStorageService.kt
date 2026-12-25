package com.thanksletter.app.core.image.application.service

import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.dto.query.ImageUploadDto
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.FILE_STORAGE_UNAVAILABLE
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.external.storage.FileStorageClient
import com.thanksletter.external.storage.FileStorageException
import java.time.Duration
import org.springframework.stereotype.Service

@Service
class ImageFileStorageService(
    private val fileStorageClient: FileStorageClient
) : ImageFileStorageUseCase {

    override fun createUploadUrl(
        upload: ImageUploadDto,
        expiration: Duration
    ): String {
        return execute {
            fileStorageClient.createUploadUrl(
                objectKey = upload.objectKey,
                contentType = upload.contentType,
                contentLength = upload.fileSize,
                expiration = expiration
            )
        }
    }

    override fun createViewUrl(
        objectKey: String,
        expiration: Duration
    ): String {
        return execute {
            fileStorageClient.createDownloadUrl(
                objectKey = objectKey,
                expiration = expiration
            )
        }
    }

    override fun validateUploaded(uploads: List<ImageUploadDto>) {
        uploads.forEach {
            val objectSize = execute { fileStorageClient.findObjectSize(objectKey = it.objectKey) }
            if (objectSize != it.fileSize) {
                throw ImageTypeException.from(codeAndMessage = IMAGE_NOT_UPLOADED)
            }
        }
    }

    override fun deleteFiles(objectKeys: List<String>): Set<String> {
        return execute { fileStorageClient.deleteObjects(objectKeys = objectKeys) }
    }

    private fun <T> execute(action: () -> T): T {
        try {
            return action()
        } catch (exception: FileStorageException) {
            throw ImageTypeException.of(
                codeAndMessage = FILE_STORAGE_UNAVAILABLE,
                detailMessage = null,
                cause = exception
            )
        }
    }
}
