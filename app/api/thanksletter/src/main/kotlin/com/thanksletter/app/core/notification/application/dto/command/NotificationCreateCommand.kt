package com.thanksletter.app.core.notification.application.dto.command

import com.thanksletter.domain.notification.NotificationType

data class NotificationCreateCommand(
    val userSeq: Long,
    val type: NotificationType,
    val actorUserSeq: Long,
    val actorName: String? = null,
    val targetId: String? = null,
    val targetTitle: String? = null
)
