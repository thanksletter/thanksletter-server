package com.thanksletter.app.core.shorturl.exception

import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_GENERATION_FAILED

internal class ShortUrlGenerationFailedException(
    detailMessage: String?,
    cause: Throwable?
) : ShortUrlTypeException(
    codeAndMessage = SHORT_URL_GENERATION_FAILED,
    detailMessage = detailMessage,
    cause = cause
)
