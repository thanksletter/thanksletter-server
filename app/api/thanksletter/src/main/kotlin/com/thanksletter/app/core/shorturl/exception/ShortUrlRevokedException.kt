package com.thanksletter.app.core.shorturl.exception

import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_REVOKED

internal class ShortUrlRevokedException(
    detailMessage: String?,
    cause: Throwable?
) : ShortUrlTypeException(
    codeAndMessage = SHORT_URL_REVOKED,
    detailMessage = detailMessage,
    cause = cause
)
