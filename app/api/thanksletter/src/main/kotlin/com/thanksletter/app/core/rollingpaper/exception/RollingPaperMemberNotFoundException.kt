package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND

internal class RollingPaperMemberNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ROLLING_PAPER_MEMBER_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
