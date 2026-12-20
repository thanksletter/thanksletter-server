package com.thanksletter.admin.core.user.exception

import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.USER_UID_GENERATION_FAILED

internal class UserUidGenerationFailedException(
    detailMessage: String?,
    cause: Throwable?
) : UserTypeException(
    codeAndMessage = USER_UID_GENERATION_FAILED,
    detailMessage = detailMessage,
    cause = cause
)
