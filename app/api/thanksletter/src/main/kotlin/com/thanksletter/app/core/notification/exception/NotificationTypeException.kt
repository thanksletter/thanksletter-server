package com.thanksletter.app.core.notification.exception

import com.thanksletter.app.core.notification.exception.NotificationCodeAndMessage.NOTIFICATION_NOT_FOUND
import com.thanksletter.modules.api.exception.BusinessException

sealed class NotificationTypeException(
    codeAndMessage: NotificationCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: NotificationCodeAndMessage): NotificationTypeException {
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: NotificationCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): NotificationTypeException {
            return when (codeAndMessage) {
                NOTIFICATION_NOT_FOUND -> NotificationNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
