package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_ALREADY_REPORTED

internal class PostItAlreadyReportedException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = POST_IT_ALREADY_REPORTED,
    detailMessage = detailMessage,
    cause = cause
)
