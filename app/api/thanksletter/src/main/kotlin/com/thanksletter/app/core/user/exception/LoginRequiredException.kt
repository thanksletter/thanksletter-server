package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED

internal class LoginRequiredException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = LOGIN_REQUIRED,
    detailMessage = detailMessage,
    cause = cause
)
