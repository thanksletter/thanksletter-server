package com.thanksletter.modules.lock.exception

import com.thanksletter.modules.lock.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS

internal class RequestInProgressException(
    detailMessage: String?,
    cause: Throwable?
) : LockTypeException(
    codeAndMessage = REQUEST_IN_PROGRESS,
    detailMessage = detailMessage,
    cause = cause
)
