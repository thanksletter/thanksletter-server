package com.thanksletter.app.core.notification.presentation.response

class NotificationMessageResponse(
    val type: String,
    val notification: NotificationResponse
) {

    companion object {
        private const val NOTIFICATION_CREATED = "NOTIFICATION_CREATED"

        fun created(notification: NotificationResponse): NotificationMessageResponse {
            return NotificationMessageResponse(
                type = NOTIFICATION_CREATED,
                notification = notification
            )
        }
    }
}
