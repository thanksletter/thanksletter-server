package com.thanksletter.app.core.user.presentation.request

data class UserNotificationUpdateRequest(
    val type: String?,
    val enabled: Boolean?
)
