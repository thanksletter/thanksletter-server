package com.thanksletter.app.test.user.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_LIMIT_EXCEEDED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUploadDto
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.app.core.user.presentation.request.ProfileImageUpdateRequest
import com.thanksletter.app.core.user.presentation.request.ProfileImageUploadRequest
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNicknameUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNotificationUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserPaperGuideUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserStatusMessageUpdateRequest
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createFriendListVisibilityUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createInvitationAutoFriendUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createNicknameUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createNotificationUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createPaperGuideUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createProfileImageDeleteHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createProfileImageUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createProfileImageUploadHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createStatusMessageUpdateHandler
import io.mockk.every
import io.mockk.justRun
import java.time.Instant
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 사용자 설정 문서화 테스트")
internal class UserSettingCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val FRIEND_LIST_VISIBILITY_PATH = "/api/users/settings/friend-list-visibility"
        private val FRIEND_LIST_VISIBILITY_REQUEST = UserFriendListVisibilityUpdateRequest(friendListPublic = true)
        private const val INVITATION_AUTO_FRIEND_PATH = "/api/users/settings/invitation-auto-friend"
        private val INVITATION_AUTO_FRIEND_REQUEST = UserInvitationAutoFriendUpdateRequest(invitationAutoFriend = false)
        private const val NOTIFICATION_PATH = "/api/users/settings/notification"
        private val NOTIFICATION_REQUEST = UserNotificationUpdateRequest(
            type = "NOTE_RECEIVED",
            enabled = false
        )
        private const val PAPER_GUIDE_PATH = "/api/users/settings/paper-guide"
        private val PAPER_GUIDE_REQUEST = UserPaperGuideUpdateRequest(guide = "WELCOME")
        private val INVALID_PAPER_GUIDE_REQUEST = UserPaperGuideUpdateRequest(guide = "UNKNOWN")
        private const val NICKNAME_PATH = "/api/users/settings/nickname"
        private val NICKNAME_REQUEST = UserNicknameUpdateRequest(nickname = "지민")
        private const val STATUS_MESSAGE_PATH = "/api/users/settings/status-message"
        private val STATUS_MESSAGE_REQUEST = UserStatusMessageUpdateRequest(statusMessage = "요즘 감사한 일이 많아요")
        private const val PROFILE_IMAGE_PATH = "/api/users/settings/profile-image"
        private const val PROFILE_IMAGE_UPLOAD_PATH = "/api/users/settings/profile-image/upload-url"
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private val PROFILE_IMAGE_UPDATE_REQUEST = ProfileImageUpdateRequest(fileId = FILE_ID)
        private val PROFILE_IMAGE_UPLOAD_REQUEST = ProfileImageUploadRequest(
            contentType = "image/jpeg",
            fileSize = 204_800L
        )
        private val PROFILE_IMAGE_UPLOAD = ProfileImageUploadDto(
            fileId = FILE_ID,
            objectKey = "profiles/$FILE_ID.jpg",
            uploadUrl = "https://bucket.s3.ap-northeast-2.amazonaws.com/profiles/$FILE_ID.jpg?X-Amz-Signature=signature",
            expiresAt = Instant.parse("2026-12-06T12:05:00Z")
        )
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var userProfileImageFacade: UserProfileImageFacade

    @Test
    @DisplayName(value = "친구 목록 공개 설정에 성공하면 204 응답을 받는다.")
    fun friendListVisibilityUpdateNoContentDocumentationTest() {
        justRun {
            userCommandService.updateFriendListVisibility(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(FRIEND_LIST_VISIBILITY_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(FRIEND_LIST_VISIBILITY_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createFriendListVisibilityUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "초대 링크 자동 친구 설정에 성공하면 204 응답을 받는다.")
    fun invitationAutoFriendUpdateNoContentDocumentationTest() {
        justRun {
            userCommandService.updateInvitationAutoFriend(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(INVITATION_AUTO_FRIEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(INVITATION_AUTO_FRIEND_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createInvitationAutoFriendUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "알림 수신 설정에 성공하면 204 응답을 받는다.")
    fun notificationUpdateNoContentDocumentationTest() {
        justRun {
            userCommandService.updateNotification(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(NOTIFICATION_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTIFICATION_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createNotificationUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 안내 확인에 성공하면 204 응답을 받는다.")
    fun paperGuideUpdateNoContentDocumentationTest() {
        justRun {
            userCommandService.updatePaperGuide(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(PAPER_GUIDE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PAPER_GUIDE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createPaperGuideUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "안내 종류가 올바르지 않으면 400 응답을 받는다.")
    fun paperGuideUpdateBadRequestDocumentationTest() {
        mockMvc.perform(
            put(PAPER_GUIDE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(INVALID_PAPER_GUIDE_REQUEST))
        )
            .andExpect(status().isBadRequest)
            .andDo(createPaperGuideUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "닉네임 변경에 성공하면 204 응답을 받는다.")
    fun nicknameUpdateNoContentDocumentationTest() {
        justRun {
            userCommandService.updateNickname(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(NICKNAME_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NICKNAME_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createNicknameUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "상태 메시지 변경에 성공하면 204 응답을 받는다.")
    fun statusMessageUpdateNoContentDocumentationTest() {
        justRun {
            userCommandService.updateStatusMessage(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(STATUS_MESSAGE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(STATUS_MESSAGE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createStatusMessageUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "프로필 사진 업로드 주소 발급에 성공하면 201 응답을 받는다.")
    fun profileImageUploadCreatedDocumentationTest() {
        every {
            userProfileImageFacade.issueProfileImageUpload(
                tlUser = any(),
                command = any(),
                issuedAt = any()
            )
        } returns PROFILE_IMAGE_UPLOAD

        mockMvc.perform(
            post(PROFILE_IMAGE_UPLOAD_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PROFILE_IMAGE_UPLOAD_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createProfileImageUploadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "프로필 사진 업로드 주소 발급 한도를 넘으면 429 응답을 받는다.")
    fun profileImageUploadLimitDocumentationTest() {
        every {
            userProfileImageFacade.issueProfileImageUpload(
                tlUser = any(),
                command = any(),
                issuedAt = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_LIMIT_EXCEEDED)

        mockMvc.perform(
            post(PROFILE_IMAGE_UPLOAD_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PROFILE_IMAGE_UPLOAD_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createProfileImageUploadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "프로필 사진 변경에 성공하면 204 응답을 받는다.")
    fun profileImageUpdateNoContentDocumentationTest() {
        justRun {
            userProfileImageFacade.updateProfileImage(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(PROFILE_IMAGE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PROFILE_IMAGE_UPDATE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createProfileImageUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "업로드 주소를 발급받지 않은 사진으로 변경하면 404 응답을 받는다.")
    fun profileImageUpdateNotFoundDocumentationTest() {
        every {
            userProfileImageFacade.updateProfileImage(
                tlUser = any(),
                command = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_NOT_FOUND)

        mockMvc.perform(
            put(PROFILE_IMAGE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PROFILE_IMAGE_UPDATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createProfileImageUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "프로필 사진 삭제에 성공하면 204 응답을 받는다.")
    fun profileImageDeleteNoContentDocumentationTest() {
        justRun { userCommandService.deleteProfileImage(tlUser = any()) }

        mockMvc.perform(delete(PROFILE_IMAGE_PATH))
            .andExpect(status().isNoContent)
            .andDo(createProfileImageDeleteHandler(identifier = IDENTIFIER))
    }
}
