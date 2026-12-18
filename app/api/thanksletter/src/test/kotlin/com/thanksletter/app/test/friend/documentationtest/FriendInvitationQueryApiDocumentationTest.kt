package com.thanksletter.app.test.friend.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.application.dto.FriendInvitationInviterDto
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendInvitationQuerySnippet.createFriendInvitationInviterHandler
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 친구 초대 링크 조회 문서화 테스트")
internal class FriendInvitationQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val INVITER_PATH = "/api/friends/invitations/{token}"
        private const val TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
        private val INVITER = FriendInvitationInviterDto(
            inviterUserSeq = 1L,
            nickname = "지민",
            own = false,
            friend = false
        )
    }

    @Autowired
    private lateinit var friendInvitationQueryService: FriendInvitationQueryUseCase

    @Test
    @DisplayName(value = "친구 초대 링크 조회에 성공하면 200 응답을 받는다.")
    fun friendInvitationInviterOkDocumentationTest() {
        every {
            friendInvitationQueryService.findFriendInvitationInviter(
                tlUser = any(),
                token = TOKEN
            )
        } returns INVITER

        mockMvc.perform(get(INVITER_PATH, TOKEN))
            .andExpect(status().isOk)
            .andDo(createFriendInvitationInviterHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없는 친구 초대 링크를 조회하면 404 응답을 받는다.")
    fun friendInvitationInviterNotFoundDocumentationTest() {
        every {
            friendInvitationQueryService.findFriendInvitationInviter(
                tlUser = any(),
                token = TOKEN
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_INVITATION_NOT_FOUND)

        mockMvc.perform(get(INVITER_PATH, TOKEN))
            .andExpect(status().isNotFound)
            .andDo(createFriendInvitationInviterHandler(identifier = IDENTIFIER))
    }
}
