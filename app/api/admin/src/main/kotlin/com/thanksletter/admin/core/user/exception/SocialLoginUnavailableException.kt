package com.thanksletter.admin.core.user.exception

import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE

internal class SocialLoginUnavailableException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = SOCIAL_LOGIN_UNAVAILABLE,
    detailMessage = detailMessage,
    cause = cause
)
