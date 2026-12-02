package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.WITHDRAWN_USER

internal class WithdrawnUserException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = WITHDRAWN_USER,
    detailMessage = detailMessage,
    cause = cause
)
