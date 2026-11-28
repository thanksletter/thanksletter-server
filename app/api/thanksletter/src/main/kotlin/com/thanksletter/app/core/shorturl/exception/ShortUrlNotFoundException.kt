package com.thanksletter.app.core.shorturl.exception

import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_NOT_FOUND

internal class ShortUrlNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : ShortUrlTypeException(
    codeAndMessage = SHORT_URL_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
