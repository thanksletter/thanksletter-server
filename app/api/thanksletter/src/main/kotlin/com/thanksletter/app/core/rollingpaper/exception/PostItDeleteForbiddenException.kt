package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_DELETE_FORBIDDEN

internal class PostItDeleteForbiddenException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = POST_IT_DELETE_FORBIDDEN,
    detailMessage = detailMessage,
    cause = cause
)
