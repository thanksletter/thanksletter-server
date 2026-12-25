package com.thanksletter.app.core.notification.application

import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface NotificationCommandUseCase {
    fun createNotification(command: NotificationCreateCommand)

    fun readNotification(
        tlUser: ThanksLetterUser,
        notificationSeq: Long,
        readAt: Instant
    )

    fun readAllNotifications(
        tlUser: ThanksLetterUser,
        readAt: Instant
    )
}
