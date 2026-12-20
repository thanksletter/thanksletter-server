package com.thanksletter.app.core.notification.presentation

import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import org.springframework.stereotype.Component

@Component
class NotificationClientValidator {

    companion object {
        const val NOTIFICATION_SEQ_INVALID_MESSAGE = "알림이 올바르지 않습니다."
    }

    fun validateNotificationSeq(notificationSeq: Long) {
        if (notificationSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = NOTIFICATION_SEQ_INVALID_MESSAGE
            )
        }
    }
}
