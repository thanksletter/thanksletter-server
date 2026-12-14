package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ALREADY_ROLLING_PAPER_MEMBER

internal class AlreadyRollingPaperMemberException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ALREADY_ROLLING_PAPER_MEMBER,
    detailMessage = detailMessage,
    cause = cause
)
