package com.thanksletter.app.core.notification.presentation.response

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
class NotificationMessageResponse(
    val type: String,
    val notification: NotificationResponse? = null
) {

    companion object {
        private const val NOTIFICATION_CREATED = "NOTIFICATION_CREATED"
        private const val CONNECTION_READY = "CONNECTION_READY"

        fun created(notification: NotificationResponse): NotificationMessageResponse {
            return NotificationMessageResponse(
                type = NOTIFICATION_CREATED,
                notification = notification
            )
        }

        fun ready(): NotificationMessageResponse {
            return NotificationMessageResponse(type = CONNECTION_READY)
        }
    }
}
