package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_HANDLED

internal class RollingPaperInvitationAlreadyHandledException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_HANDLED,
    detailMessage = detailMessage,
    cause = cause
)
