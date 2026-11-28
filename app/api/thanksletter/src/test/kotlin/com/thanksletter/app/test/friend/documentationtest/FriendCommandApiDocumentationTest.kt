package com.thanksletter.app.test.friend.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.friend.presentation.FriendCommandApi
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendCommandSnippet.createFriendDeleteHandler
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [FriendCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        FriendClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 친구 삭제 문서화 테스트")
internal class FriendCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val DELETE_PATH = "/api/friends/{friendUserSeq}"
        private const val FRIEND_USER_SEQ = 2L
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var friendFacade: FriendFacade

    @Test
    @DisplayName(value = "친구 삭제에 성공하면 204 응답을 받는다.")
    fun friendDeleteNoContentDocumentationTest() {
        justRun {
            friendFacade.deleteFriendByFriendUserSeq(
                tlUser = any(),
                friendUserSeq = any()
            )
        }

        mockMvc.perform(delete(DELETE_PATH, FRIEND_USER_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createFriendDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자를 삭제하면 404 응답을 받는다.")
    fun notFriendDeleteNotFoundDocumentationTest() {
        every {
            friendFacade.deleteFriendByFriendUserSeq(
                tlUser = any(),
                friendUserSeq = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_NOT_FOUND)

        mockMvc.perform(delete(DELETE_PATH, FRIEND_USER_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createFriendDeleteHandler(identifier = IDENTIFIER))
    }
}
