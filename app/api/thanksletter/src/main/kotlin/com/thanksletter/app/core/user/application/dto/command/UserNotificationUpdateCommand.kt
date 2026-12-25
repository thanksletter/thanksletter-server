package com.thanksletter.app.core.user.application.dto.command

import com.thanksletter.domain.notification.NotificationType

data class UserNotificationUpdateCommand(
    val type: NotificationType,
    val enabled: Boolean
)
