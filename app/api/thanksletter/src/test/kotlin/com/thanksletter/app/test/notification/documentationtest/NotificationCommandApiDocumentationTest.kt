package com.thanksletter.app.test.notification.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.exception.NotificationCodeAndMessage.NOTIFICATION_NOT_FOUND
import com.thanksletter.app.core.notification.exception.NotificationTypeException
import com.thanksletter.app.test.notification.documentationtest.snippet.NotificationCommandSnippet.createReadAllHandler
import com.thanksletter.app.test.notification.documentationtest.snippet.NotificationCommandSnippet.createReadHandler
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 알림 읽음 처리 문서화 테스트")
internal class NotificationCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val READ_PATH = "/api/notifications/{notificationSeq}/read"
        private const val READ_ALL_PATH = "/api/notifications/read"
        private const val NOTIFICATION_SEQ = 21L
    }

    @Autowired
    private lateinit var notificationCommandService: NotificationCommandUseCase

    @Test
    @DisplayName(value = "알림 읽음 처리에 성공하면 204 응답을 받는다.")
    fun readNoContentDocumentationTest() {
        justRun { notificationCommandService.readNotification(tlUser = any(), notificationSeq = NOTIFICATION_SEQ, readAt = any()) }

        mockMvc.perform(post(READ_PATH, NOTIFICATION_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createReadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "알림 번호가 올바르지 않으면 400 응답을 받는다.")
    fun readBadRequestDocumentationTest() {
        mockMvc.perform(post(READ_PATH, 0L))
            .andExpect(status().isBadRequest)
            .andDo(createReadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내 알림이 아니거나 없으면 404 응답을 받는다.")
    fun readNotFoundDocumentationTest() {
        every {
            notificationCommandService.readNotification(tlUser = any(), notificationSeq = NOTIFICATION_SEQ, readAt = any())
        } throws NotificationTypeException.from(codeAndMessage = NOTIFICATION_NOT_FOUND)

        mockMvc.perform(post(READ_PATH, NOTIFICATION_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createReadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "알림 모두 읽음 처리에 성공하면 204 응답을 받는다.")
    fun readAllNoContentDocumentationTest() {
        justRun { notificationCommandService.readAllNotifications(tlUser = any(), readAt = any()) }

        mockMvc.perform(post(READ_ALL_PATH))
            .andExpect(status().isNoContent)
            .andDo(createReadAllHandler(identifier = IDENTIFIER))
    }
}
