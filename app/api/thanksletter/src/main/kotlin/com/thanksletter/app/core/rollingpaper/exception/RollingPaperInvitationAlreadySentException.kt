package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_SENT

internal class RollingPaperInvitationAlreadySentException(
    detailMessage: String?,
    cause: Throwable?
) : RollingPaperTypeException(
    codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_SENT,
    detailMessage = detailMessage,
    cause = cause
)
