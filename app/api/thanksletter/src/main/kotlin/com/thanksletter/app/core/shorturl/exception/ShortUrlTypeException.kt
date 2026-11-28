package com.thanksletter.app.core.shorturl.exception

import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_GENERATION_FAILED
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_NOT_FOUND
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_REVOKED
import com.thanksletter.modules.api.exception.BusinessException

sealed class ShortUrlTypeException(
    codeAndMessage: ShortUrlCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: ShortUrlCodeAndMessage): ShortUrlTypeException {
            val exception = of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
            return exception
        }

        fun of(
            codeAndMessage: ShortUrlCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): ShortUrlTypeException {
            val exception = when (codeAndMessage) {
                SHORT_URL_NOT_FOUND -> ShortUrlNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                SHORT_URL_REVOKED -> ShortUrlRevokedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                SHORT_URL_GENERATION_FAILED -> ShortUrlGenerationFailedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
            return exception
        }
    }
}
