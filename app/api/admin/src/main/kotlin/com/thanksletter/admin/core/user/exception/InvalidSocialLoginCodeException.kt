package com.thanksletter.admin.core.user.exception

import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE

internal class InvalidSocialLoginCodeException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = INVALID_SOCIAL_LOGIN_CODE,
    detailMessage = detailMessage,
    cause = cause
)
