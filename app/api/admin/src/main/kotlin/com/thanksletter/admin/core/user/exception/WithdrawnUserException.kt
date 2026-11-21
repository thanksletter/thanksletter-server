package com.thanksletter.admin.core.user.exception

import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.WITHDRAWN_USER

internal class WithdrawnUserException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = WITHDRAWN_USER,
    detailMessage = detailMessage,
    cause = cause
)
