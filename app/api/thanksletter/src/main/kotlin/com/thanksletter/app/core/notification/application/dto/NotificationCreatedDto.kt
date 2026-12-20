package com.thanksletter.app.core.notification.application.dto

data class NotificationCreatedDto(
    val userSeq: Long,
    val notification: NotificationDto
)
