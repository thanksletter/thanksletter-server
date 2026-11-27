package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED

internal class RollingPaperPasswordAttemptExceededException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED,
    detailMessage = detailMessage,
    cause = cause
)
