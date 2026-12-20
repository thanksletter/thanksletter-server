package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_NOT_FOUND

internal class RollingPaperInvitationNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ROLLING_PAPER_INVITATION_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
