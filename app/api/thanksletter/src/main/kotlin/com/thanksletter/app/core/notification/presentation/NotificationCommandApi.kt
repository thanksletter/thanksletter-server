package com.thanksletter.app.core.notification.presentation

import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/notifications"])
class NotificationCommandApi(
    private val notificationCommandService: NotificationCommandUseCase,
    private val validator: NotificationClientValidator
) {

    @PostMapping(path = ["/{notificationSeq}/read"])
    fun readNotification(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "notificationSeq") notificationSeq: Long
    ): ApiResponse<Unit> {
        validator.validateNotificationSeq(notificationSeq = notificationSeq)
        notificationCommandService.readNotification(
            tlUser = thanksLetterUser,
            notificationSeq = notificationSeq,
            readAt = Instant.now()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/read"])
    fun readAllNotifications(
        @LoginOnly thanksLetterUser: ThanksLetterUser
    ): ApiResponse<Unit> {
        notificationCommandService.readAllNotifications(
            tlUser = thanksLetterUser,
            readAt = Instant.now()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
