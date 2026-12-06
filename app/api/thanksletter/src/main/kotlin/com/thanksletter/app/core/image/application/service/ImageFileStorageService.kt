package com.thanksletter.app.core.image.application.service

import com.thanksletter.app.core.image.application.dto.ImageUploadDto
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.FILE_STORAGE_UNAVAILABLE
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.external.storage.s3.S3FileStorageClient
import com.thanksletter.external.storage.s3.exception.S3FileStorageException
import java.time.Duration
import org.springframework.stereotype.Service

@Service
class ImageFileStorageService(
    private val s3FileStorageClient: S3FileStorageClient
) {

    fun createUploadUrl(
        upload: ImageUploadDto,
        expiration: Duration
    ): String {
        return execute {
            s3FileStorageClient.createUploadUrl(
                objectKey = upload.objectKey,
                contentType = upload.contentType,
                contentLength = upload.fileSize,
                expiration = expiration
            )
        }
    }

    fun createViewUrl(
        objectKey: String,
        expiration: Duration
    ): String {
        return execute {
            s3FileStorageClient.createDownloadUrl(
                objectKey = objectKey,
                expiration = expiration
            )
        }
    }

    fun validateUploaded(uploads: List<ImageUploadDto>) {
        uploads.forEach {
            val objectSize = execute { s3FileStorageClient.findObjectSize(objectKey = it.objectKey) }
            if (objectSize != it.fileSize) {
                throw ImageTypeException.from(codeAndMessage = IMAGE_NOT_UPLOADED)
            }
        }
    }

    private fun <T> execute(action: () -> T): T {
        try {
            return action()
        } catch (exception: S3FileStorageException) {
            throw ImageTypeException.of(
                codeAndMessage = FILE_STORAGE_UNAVAILABLE,
                detailMessage = null,
                cause = exception
            )
        }
    }
}
