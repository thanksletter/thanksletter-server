package com.thanksletter.app.core.notification.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class NotificationCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    NOTIFICATION_NOT_FOUND(
        code = 404,
        message = "알림을 찾을 수 없습니다."
    )
}
