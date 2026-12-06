package com.thanksletter.app.core.image.exception

import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.FILE_STORAGE_UNAVAILABLE

internal class FileStorageUnavailableException(
    detailMessage: String?,
    cause: Throwable?
) : ImageTypeException(
    codeAndMessage = FILE_STORAGE_UNAVAILABLE,
    detailMessage = detailMessage,
    cause = cause
)
