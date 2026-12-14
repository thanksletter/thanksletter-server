package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_BLOCKED_USER

internal class AlreadyBlockedUserException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = ALREADY_BLOCKED_USER,
    detailMessage = detailMessage,
    cause = cause
)
