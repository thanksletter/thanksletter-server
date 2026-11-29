package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND

internal class UserNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = USER_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
