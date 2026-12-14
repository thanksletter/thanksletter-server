package com.thanksletter.app.core.image.exception

import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_LIMIT_EXCEEDED

internal class ImageUploadLimitExceededException(
    detailMessage: String?,
    cause: Throwable?
) : ImageTypeException(
    codeAndMessage = IMAGE_UPLOAD_LIMIT_EXCEEDED,
    detailMessage = detailMessage,
    cause = cause
)
