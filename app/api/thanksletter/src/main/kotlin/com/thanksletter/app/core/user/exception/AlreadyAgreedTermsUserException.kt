package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_AGREED_TERMS_USER

internal class AlreadyAgreedTermsUserException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = ALREADY_AGREED_TERMS_USER,
    detailMessage = detailMessage,
    cause = cause
)
