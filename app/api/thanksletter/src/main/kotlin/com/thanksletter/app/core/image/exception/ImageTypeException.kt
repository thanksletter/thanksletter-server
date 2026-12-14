package com.thanksletter.app.core.image.exception

import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.FILE_STORAGE_UNAVAILABLE
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_LIMIT_EXCEEDED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.modules.api.exception.BusinessException

sealed class ImageTypeException(
    codeAndMessage: ImageCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: ImageCodeAndMessage): ImageTypeException {
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: ImageCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): ImageTypeException {
            return when (codeAndMessage) {
                IMAGE_UPLOAD_LIMIT_EXCEEDED -> ImageUploadLimitExceededException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                IMAGE_UPLOAD_NOT_FOUND -> ImageUploadNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                IMAGE_NOT_UPLOADED -> ImageNotUploadedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                IMAGE_ALREADY_USED -> ImageAlreadyUsedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FILE_STORAGE_UNAVAILABLE -> FileStorageUnavailableException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
