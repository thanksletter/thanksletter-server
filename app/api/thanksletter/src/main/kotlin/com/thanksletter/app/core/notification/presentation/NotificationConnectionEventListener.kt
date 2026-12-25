package com.thanksletter.app.core.notification.presentation

import com.thanksletter.app.core.notification.application.dto.command.NotificationCreatedDto
import com.thanksletter.app.core.user.application.dto.command.LoginSessionDeletedDto
import com.thanksletter.app.core.user.application.dto.command.UserLoginSessionsDeletedDto
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener

@Component
class NotificationConnectionEventListener(
    private val notificationConnectionHandler: NotificationConnectionHandler
) {

    @TransactionalEventListener
    fun sendCreatedNotification(notificationCreated: NotificationCreatedDto) {
        notificationConnectionHandler.sendNotification(
            userSeq = notificationCreated.userSeq,
            notification = notificationCreated.notification
        )
    }

    @EventListener
    fun closeLoggedOutConnections(loginSessionDeleted: LoginSessionDeletedDto) {
        notificationConnectionHandler.closeLoginSessionConnections(
            userSeq = loginSessionDeleted.userSeq,
            loginSessionId = loginSessionDeleted.sessionId
        )
    }

    @EventListener
    fun closeUserConnections(userLoginSessionsDeleted: UserLoginSessionsDeletedDto) {
        notificationConnectionHandler.closeUserConnections(userSeq = userLoginSessionsDeleted.userSeq)
    }
}
