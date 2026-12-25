package com.thanksletter.app.test.notification.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.notification.application.dto.query.NotificationDto
import com.thanksletter.app.test.notification.documentationtest.snippet.NotificationQuerySnippet.createNotificationsHandler
import com.thanksletter.app.test.notification.documentationtest.snippet.NotificationQuerySnippet.createUnreadCountHandler
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import io.mockk.every
import java.time.LocalDateTime
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 알림 조회 문서화 테스트")
internal class NotificationQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val NOTIFICATIONS_PATH = "/api/notifications"
        private const val UNREAD_COUNT_PATH = "/api/notifications/unread/count"
        private val NOTIFICATIONS = listOf(
            NotificationDto(
                notificationSeq = 21L,
                type = NOTE_RECEIVED,
                message = "지민 님이 쪽지를 보냈어요.",
                targetId = "15",
                createdAt = LocalDateTime.of(2026, 12, 20, 12, 0),
                readAt = null
            ),
            NotificationDto(
                notificationSeq = 20L,
                type = FRIEND_ADDED,
                message = "민서 님과 친구가 됐어요.",
                targetId = null,
                createdAt = LocalDateTime.of(2026, 12, 19, 9, 30),
                readAt = LocalDateTime.of(2026, 12, 19, 10, 0)
            )
        )
    }

    @Autowired
    private lateinit var notificationQueryService: NotificationQueryUseCase

    @Test
    @DisplayName(value = "알림 목록 조회에 성공하면 200 응답을 받는다.")
    fun notificationsOkDocumentationTest() {
        every { notificationQueryService.findNotificationsByCursor(tlUser = any(), cursor = any()) } returns NOTIFICATIONS

        mockMvc.perform(
            get(NOTIFICATIONS_PATH)
                .param("index", "22")
                .param("limit", "20")
        )
            .andExpect(status().isOk)
            .andDo(createNotificationsHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "다음 페이지 정보가 올바르지 않으면 400 응답을 받는다.")
    fun notificationsBadRequestDocumentationTest() {
        mockMvc.perform(
            get(NOTIFICATIONS_PATH)
                .param("index", "0")
        )
            .andExpect(status().isBadRequest)
            .andDo(createNotificationsHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "안 읽은 알림 개수 조회에 성공하면 200 응답을 받는다.")
    fun unreadCountOkDocumentationTest() {
        every { notificationQueryService.countUnreadNotifications(tlUser = any()) } returns 3L

        mockMvc.perform(get(UNREAD_COUNT_PATH))
            .andExpect(status().isOk)
            .andDo(createUnreadCountHandler(identifier = IDENTIFIER))
    }
}
