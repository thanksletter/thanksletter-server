package com.thanksletter.app.test.user.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.query.UserProfileDto
import com.thanksletter.app.core.user.application.dto.query.UserSummaryDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.app.core.user.persistence.dto.UserStatsDto
import com.thanksletter.app.test.user.documentationtest.snippet.UserQuerySnippet.createUserByUidHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserQuerySnippet.createUserProfileHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserQuerySnippet.createUserStatsHandler
import io.mockk.every
import java.time.LocalDateTime
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 내 정보 조회 문서화 테스트")
internal class UserQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val PROFILE_PATH = "/api/users/me"
        private const val STATS_PATH = "/api/users/me/stats"
        private const val UID_PATH = "/api/users/uids/{uid}"
        private const val UID = "A1B2C3"
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private val USER_SUMMARY = UserSummaryDto(
            userSeq = 2L,
            nickname = "가람"
        )
        private val USER_STATS = UserStatsDto(
            receivedNoteCount = 5L,
            sentNoteCount = 9L,
            friendCount = 6L,
            postItCount = 6L,
            rollingPaperCount = 2L
        )
        private val USER_PROFILE = UserProfileDto(
            userSeq = 1L,
            uid = "A1B2C3",
            nickname = "지민",
            randomNickname = false,
            profileImageUrl = "https://bucket.s3.ap-northeast-2.amazonaws.com/profiles/$FILE_ID.jpg?X-Amz-Signature=signature",
            profileImageFileId = FILE_ID,
            friendListPublic = true,
            invitationAutoFriend = true,
            noteNotification = true,
            friendRequestNotification = true,
            postItNotification = true,
            termsAgreed = true,
            statusMessage = "요즘 감사한 일이 많아요",
            paperWelcomeSeen = true,
            paperCoachSeen = false,
            paperShareSeen = true,
            joinedAt = LocalDateTime.of(2026, 12, 1, 9, 0)
        )
    }

    @Autowired
    private lateinit var userQueryService: UserQueryUseCase

    @Autowired
    private lateinit var userProfileImageFacade: UserProfileImageFacade

    @Test
    @DisplayName(value = "내 정보 조회에 성공하면 200 응답을 받는다.")
    fun userProfileOkDocumentationTest() {
        every { userProfileImageFacade.findUserProfile(tlUser = any()) } returns USER_PROFILE

        mockMvc.perform(get(PROFILE_PATH))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.joinedAt").value("2026-12-01T09:00:00Z"))
            .andExpect(jsonPath("$.data.paperWelcomeSeen").value(true))
            .andExpect(jsonPath("$.data.paperCoachSeen").value(false))
            .andExpect(jsonPath("$.data.paperShareSeen").value(true))
            .andDo(createUserProfileHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "사용자가 없으면 404 응답을 받는다.")
    fun userProfileNotFoundDocumentationTest() {
        every { userProfileImageFacade.findUserProfile(tlUser = any()) } throws UserTypeException.from(codeAndMessage = USER_NOT_FOUND)

        mockMvc.perform(get(PROFILE_PATH))
            .andExpect(status().isNotFound)
            .andDo(createUserProfileHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내 통계 조회에 성공하면 200 응답을 받는다.")
    fun userStatsOkDocumentationTest() {
        every { userQueryService.findUserStats(tlUser = any()) } returns USER_STATS

        mockMvc.perform(get(STATS_PATH))
            .andExpect(status().isOk)
            .andDo(createUserStatsHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "UID로 사용자 조회에 성공하면 200 응답을 받는다.")
    fun userByUidOkDocumentationTest() {
        every { userQueryService.findUserByUid(tlUser = any(), uid = UID) } returns USER_SUMMARY

        mockMvc.perform(get(UID_PATH, UID))
            .andExpect(status().isOk)
            .andDo(createUserByUidHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "UID에 해당하는 사용자가 없으면 404 응답을 받는다.")
    fun userByUidNotFoundDocumentationTest() {
        every { userQueryService.findUserByUid(tlUser = any(), uid = UID) } throws UserTypeException.from(codeAndMessage = USER_NOT_FOUND)

        mockMvc.perform(get(UID_PATH, UID))
            .andExpect(status().isNotFound)
            .andDo(createUserByUidHandler(identifier = IDENTIFIER))
    }
}
