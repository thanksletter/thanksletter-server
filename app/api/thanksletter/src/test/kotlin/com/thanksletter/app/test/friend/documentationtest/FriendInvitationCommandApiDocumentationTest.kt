package com.thanksletter.app.test.friend.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.friend.application.dto.command.FriendInvitationDto
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult.FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendInvitationCommandSnippet.createFriendInvitationAcceptHandler
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendInvitationCommandSnippet.createFriendInvitationIssueHandler
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 친구 초대 링크 문서화 테스트")
internal class FriendInvitationCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val ISSUE_PATH = "/api/friends/invitations"
        private const val ACCEPT_PATH = "/api/friends/invitations/{token}/accept"
        private const val TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
        private val FRIEND_INVITATION = FriendInvitationDto(
            token = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF",
            shortUrl = "https://tl.example/s/aB3xK9pQ"
        )
    }

    @Autowired
    private lateinit var friendFacade: FriendFacade

    @Test
    @DisplayName(value = "친구 초대 링크 발급에 성공하면 200 응답을 받는다.")
    fun friendInvitationIssueOkDocumentationTest() {
        every { friendFacade.issueFriendInvitation(tlUser = any()) } returns FRIEND_INVITATION

        mockMvc.perform(post(ISSUE_PATH))
            .andExpect(status().isOk)
            .andDo(createFriendInvitationIssueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구 초대 링크 수락에 성공하면 200 응답을 받는다.")
    fun friendInvitationAcceptOkDocumentationTest() {
        every {
            friendFacade.acceptFriendInvitation(
                tlUser = any(),
                command = any()
            )
        } returns FRIEND

        mockMvc.perform(post(ACCEPT_PATH, TOKEN))
            .andExpect(status().isOk)
            .andDo(createFriendInvitationAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없는 친구 초대 링크를 수락하면 404 응답을 받는다.")
    fun friendInvitationAcceptNotFoundDocumentationTest() {
        every {
            friendFacade.acceptFriendInvitation(
                tlUser = any(),
                command = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_INVITATION_NOT_FOUND)

        mockMvc.perform(post(ACCEPT_PATH, TOKEN))
            .andExpect(status().isNotFound)
            .andDo(createFriendInvitationAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 친구인 사람의 친구 초대 링크를 수락하면 409 응답을 받는다.")
    fun friendInvitationAcceptConflictDocumentationTest() {
        every {
            friendFacade.acceptFriendInvitation(
                tlUser = any(),
                command = any()
            )
        } throws FriendTypeException.from(codeAndMessage = ALREADY_FRIEND)

        mockMvc.perform(post(ACCEPT_PATH, TOKEN))
            .andExpect(status().isConflict)
            .andDo(createFriendInvitationAcceptHandler(identifier = IDENTIFIER))
    }
}
