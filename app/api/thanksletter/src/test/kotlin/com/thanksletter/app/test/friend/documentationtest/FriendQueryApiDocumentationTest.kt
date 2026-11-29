package com.thanksletter.app.test.friend.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.friend.presentation.FriendQueryApi
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendQuerySnippet.createFriendSummariesHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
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
    controllers = [FriendQueryApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        FriendClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 친구 목록 조회 문서화 테스트")
internal class FriendQueryApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val SUMMARIES_PATH = "/api/friends"
        private val FRIEND_SUMMARIES = listOf(
            FriendSummaryDto(
                friendSeq = 12L,
                userSeq = 2L,
                nickname = "민서"
            ),
            FriendSummaryDto(
                friendSeq = 11L,
                userSeq = 3L,
                nickname = "서준"
            )
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var friendQueryService: FriendQueryUseCase

    @Test
    @DisplayName(value = "친구 목록 조회에 성공하면 200 응답을 받는다.")
    fun friendSummariesOkDocumentationTest() {
        every {
            friendQueryService.findFriendSummariesByUserSeqAndCursor(
                tlUser = any(),
                userSeq = any(),
                cursor = any()
            )
        } returns FRIEND_SUMMARIES

        mockMvc.perform(
            get(SUMMARIES_PATH)
                .param("userSeq", "3")
                .param("index", "20")
                .param("limit", "1")
        )
            .andExpect(status().isOk)
            .andDo(createFriendSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구 목록을 공개하지 않은 사용자의 친구 목록을 조회하면 403 응답을 받는다.")
    fun privateFriendSummariesForbiddenDocumentationTest() {
        every {
            friendQueryService.findFriendSummariesByUserSeqAndCursor(
                tlUser = any(),
                userSeq = any(),
                cursor = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "친구 목록을 공개하지 않은 사용자입니다."
        )

        mockMvc.perform(
            get(SUMMARIES_PATH)
                .param("userSeq", "3")
                .param("index", "20")
                .param("limit", "1")
        )
            .andExpect(status().isForbidden)
            .andDo(createFriendSummariesHandler(identifier = IDENTIFIER))
    }
}
