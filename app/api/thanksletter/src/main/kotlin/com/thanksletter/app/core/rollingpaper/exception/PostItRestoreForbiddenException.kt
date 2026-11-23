package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_FORBIDDEN

internal class PostItRestoreForbiddenException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = POST_IT_RESTORE_FORBIDDEN,
    detailMessage = detailMessage,
    cause = cause
)
