package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED

internal class PostItRestoreExpiredException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = POST_IT_RESTORE_EXPIRED,
    detailMessage = detailMessage,
    cause = cause
)
