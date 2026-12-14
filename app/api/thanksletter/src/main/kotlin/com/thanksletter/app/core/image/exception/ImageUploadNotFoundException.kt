package com.thanksletter.app.core.image.exception

import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND

internal class ImageUploadNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : ImageTypeException(
    codeAndMessage = IMAGE_UPLOAD_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
