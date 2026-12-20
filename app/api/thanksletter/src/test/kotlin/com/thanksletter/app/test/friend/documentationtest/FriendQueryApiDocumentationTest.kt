package com.thanksletter.app.test.friend.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendQuerySnippet.createFriendSummariesHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 친구 목록 조회 문서화 테스트")
internal class FriendQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val SUMMARIES_PATH = "/api/friends"
        private val PROFILE_IMAGE_URLS = mapOf(2L to "https://image.example.com/profile.jpg")
        private val FRIEND_SUMMARIES = listOf(
            FriendSummaryDto(
                friendSeq = 12L,
                userSeq = 2L,
                nickname = "민서",
                statusMessage = "요즘 감사한 일이 많아요",
                memo = "대학 동기"
            ),
            FriendSummaryDto(
                friendSeq = 11L,
                userSeq = 3L,
                nickname = "서준",
                statusMessage = null,
                memo = null
            )
        )
    }

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var userProfileImageFacade: UserProfileImageFacade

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
        every { userProfileImageFacade.findProfileImageUrlsByUserSeqs(userSeqs = any()) } returns PROFILE_IMAGE_URLS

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
