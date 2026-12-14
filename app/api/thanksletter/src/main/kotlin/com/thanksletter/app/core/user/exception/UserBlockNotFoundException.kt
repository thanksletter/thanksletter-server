package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_BLOCK_NOT_FOUND

internal class UserBlockNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = USER_BLOCK_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
