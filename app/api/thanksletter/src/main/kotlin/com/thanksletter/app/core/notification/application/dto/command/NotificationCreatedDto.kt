package com.thanksletter.app.core.notification.application.dto.command

import com.thanksletter.app.core.notification.application.dto.query.NotificationDto

data class NotificationCreatedDto(
    val userSeq: Long,
    val notification: NotificationDto
)
