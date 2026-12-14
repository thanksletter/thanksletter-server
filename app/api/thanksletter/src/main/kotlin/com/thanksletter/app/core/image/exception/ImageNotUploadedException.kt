package com.thanksletter.app.core.image.exception

import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED

internal class ImageNotUploadedException(
    detailMessage: String?,
    cause: Throwable?
) : ImageTypeException(
    codeAndMessage = IMAGE_NOT_UPLOADED,
    detailMessage = detailMessage,
    cause = cause
)
