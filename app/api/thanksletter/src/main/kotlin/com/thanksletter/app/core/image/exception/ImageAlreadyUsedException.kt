package com.thanksletter.app.core.image.exception

import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED

internal class ImageAlreadyUsedException(
    detailMessage: String?,
    cause: Throwable?
) : ImageTypeException(
    codeAndMessage = IMAGE_ALREADY_USED,
    detailMessage = detailMessage,
    cause = cause
)
