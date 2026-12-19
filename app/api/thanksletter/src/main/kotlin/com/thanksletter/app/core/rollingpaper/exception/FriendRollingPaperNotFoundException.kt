package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.FRIEND_ROLLING_PAPER_NOT_FOUND

internal class FriendRollingPaperNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = FRIEND_ROLLING_PAPER_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
