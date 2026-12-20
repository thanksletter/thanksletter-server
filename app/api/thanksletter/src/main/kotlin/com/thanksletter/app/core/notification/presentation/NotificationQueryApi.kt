package com.thanksletter.app.core.notification.presentation

import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.notification.presentation.response.NotificationResponse
import com.thanksletter.app.core.notification.presentation.response.NotificationUnreadCountResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/notifications"])
class NotificationQueryApi(
    private val notificationQueryService: NotificationQueryUseCase
) {

    @GetMapping
    fun findNotificationsByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<NotificationResponse>> {
        val notifications = notificationQueryService.findNotificationsByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = notifications.map { NotificationResponse.from(notification = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/unread/count"])
    fun countUnreadNotifications(
        @LoginOnly thanksLetterUser: ThanksLetterUser
    ): ApiResponse<NotificationUnreadCountResponse> {
        val unreadCount = notificationQueryService.countUnreadNotifications(tlUser = thanksLetterUser)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = NotificationUnreadCountResponse(unreadCount = unreadCount)
        )
    }
}
