package com.thanksletter.app.core.notification.application

import com.thanksletter.app.core.notification.application.dto.query.NotificationDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface NotificationQueryUseCase {
    fun findNotificationsByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NotificationDto>

    fun countUnreadNotifications(tlUser: ThanksLetterUser): Long
}
