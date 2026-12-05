package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE

internal class InvalidLoginStateException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = INVALID_LOGIN_STATE,
    detailMessage = detailMessage,
    cause = cause
)
