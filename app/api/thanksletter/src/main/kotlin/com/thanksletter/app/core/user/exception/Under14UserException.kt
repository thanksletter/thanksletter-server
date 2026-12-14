package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.UNDER_14_USER

internal class Under14UserException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = UNDER_14_USER,
    detailMessage = detailMessage,
    cause = cause
)
