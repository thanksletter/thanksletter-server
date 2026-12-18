package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS

internal class PersonalRollingPaperAlreadyExistsException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = PERSONAL_ROLLING_PAPER_ALREADY_EXISTS,
    detailMessage = detailMessage,
    cause = cause
)
