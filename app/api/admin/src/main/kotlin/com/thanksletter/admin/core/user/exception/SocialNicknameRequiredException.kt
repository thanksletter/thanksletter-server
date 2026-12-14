package com.thanksletter.admin.core.user.exception

import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED

internal class SocialNicknameRequiredException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = SOCIAL_NICKNAME_REQUIRED,
    detailMessage = detailMessage,
    cause = cause
)
