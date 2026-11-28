package com.thanksletter.app.test.friend.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto
import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.friend.presentation.FriendRequestQueryApi
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendRequestQuerySnippet.createReceivedFriendRequestSummariesHandler
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendRequestQuerySnippet.createSentFriendRequestSummariesHandler
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [FriendRequestQueryApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        FriendClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 받은 친구 요청 목록 조회 문서화 테스트")
internal class FriendRequestQueryApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val RECEIVED_PATH = "/api/friends/requests/received"
        private const val SENT_PATH = "/api/friends/requests/sent"
        private val FRIEND_REQUEST_SUMMARIES = listOf(
            FriendRequestSummaryDto(
                friendRequestSeq = 12L,
                userSeq = 2L,
                nickname = "민서"
            ),
            FriendRequestSummaryDto(
                friendRequestSeq = 11L,
                userSeq = 3L,
                nickname = "서준"
            )
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var friendRequestQueryService: FriendRequestQueryUseCase

    @Test
    @DisplayName(value = "받은 친구 요청 목록 조회에 성공하면 200 응답을 받는다.")
    fun receivedFriendRequestSummariesOkDocumentationTest() {
        every {
            friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns FRIEND_REQUEST_SUMMARIES

        mockMvc.perform(
            get(RECEIVED_PATH)
                .param("index", "20")
                .param("limit", "1")
        )
            .andExpect(status().isOk)
            .andDo(createReceivedFriendRequestSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "보낸 친구 요청 목록 조회에 성공하면 200 응답을 받는다.")
    fun sentFriendRequestSummariesOkDocumentationTest() {
        every {
            friendRequestQueryService.findSentFriendRequestSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns FRIEND_REQUEST_SUMMARIES

        mockMvc.perform(
            get(SENT_PATH)
                .param("index", "20")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andDo(createSentFriendRequestSummariesHandler(identifier = IDENTIFIER))
    }
}
