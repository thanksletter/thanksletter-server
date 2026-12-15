package com.thanksletter.app.test.user.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNicknameUpdateRequest
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createFriendListVisibilityUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createInvitationAutoFriendUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createNicknameUpdateHandler
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 사용자 설정 문서화 테스트")
internal class UserSettingCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val FRIEND_LIST_VISIBILITY_PATH = "/api/users/settings/friend-list-visibility"
        private val FRIEND_LIST_VISIBILITY_REQUEST = UserFriendListVisibilityUpdateRequest(friendListPublic = true)
        private const val INVITATION_AUTO_FRIEND_PATH = "/api/users/settings/invitation-auto-friend"
        private val INVITATION_AUTO_FRIEND_REQUEST = UserInvitationAutoFriendUpdateRequest(invitationAutoFriend = false)
        private const val NICKNAME_PATH = "/api/users/settings/nickname"
        private val NICKNAME_REQUEST = UserNicknameUpdateRequest(nickname = "지민")
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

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
}
