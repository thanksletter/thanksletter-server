package com.thanksletter.app.test.user.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.presentation.UserClientValidator
import com.thanksletter.app.core.user.presentation.UserSettingCommandApi
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createFriendListVisibilityUpdateHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserSettingCommandSnippet.createInvitationAutoFriendUpdateHandler
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [UserSettingCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        UserClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 사용자 설정 문서화 테스트")
internal class UserSettingCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val FRIEND_LIST_VISIBILITY_PATH = "/api/users/settings/friend-list-visibility"
        private val FRIEND_LIST_VISIBILITY_REQUEST = UserFriendListVisibilityUpdateRequest(friendListPublic = true)
        private const val INVITATION_AUTO_FRIEND_PATH = "/api/users/settings/invitation-auto-friend"
        private val INVITATION_AUTO_FRIEND_REQUEST = UserInvitationAutoFriendUpdateRequest(invitationAutoFriend = false)
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockkBean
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
}
