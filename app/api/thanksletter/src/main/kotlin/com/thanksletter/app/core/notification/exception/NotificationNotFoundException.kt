package com.thanksletter.app.core.notification.exception

import com.thanksletter.app.core.notification.exception.NotificationCodeAndMessage.NOTIFICATION_NOT_FOUND

internal class NotificationNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : NotificationTypeException(
    codeAndMessage = NOTIFICATION_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
