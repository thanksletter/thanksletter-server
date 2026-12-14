package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND

internal class RollingPaperNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ROLLING_PAPER_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
