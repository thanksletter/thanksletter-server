package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_JOIN_LOCKED

internal class RollingPaperJoinLockedException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ROLLING_PAPER_JOIN_LOCKED,
    detailMessage = detailMessage,
    cause = cause
)
