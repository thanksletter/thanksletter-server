package com.thanksletter.app.test.friend.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.friend.application.dto.FriendInvitationDto
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.friend.presentation.FriendInvitationCommandApi
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendInvitationCommandSnippet.createFriendInvitationIssueHandler
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [FriendInvitationCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(value = [SecurityConfiguration::class])
@DisplayName(value = "[DocumentationTest] 친구 초대 링크 문서화 테스트")
internal class FriendInvitationCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val ISSUE_PATH = "/api/friends/invitations"
        private val FRIEND_INVITATION = FriendInvitationDto(
            token = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF",
            shortUrl = "https://tl.example/s/aB3xK9pQ"
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var friendFacade: FriendFacade

    @Test
    @DisplayName(value = "친구 초대 링크 발급에 성공하면 200 응답을 받는다.")
    fun friendInvitationIssueOkDocumentationTest() {
        every { friendFacade.issueFriendInvitation(tlUser = any()) } returns FRIEND_INVITATION

        mockMvc.perform(post(ISSUE_PATH))
            .andExpect(status().isOk)
            .andDo(createFriendInvitationIssueHandler(identifier = IDENTIFIER))
    }
}
