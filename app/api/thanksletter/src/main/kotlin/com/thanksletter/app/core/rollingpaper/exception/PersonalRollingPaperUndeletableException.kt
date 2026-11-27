package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE

internal class PersonalRollingPaperUndeletableException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = PERSONAL_ROLLING_PAPER_UNDELETABLE,
    detailMessage = detailMessage,
    cause = cause
)
