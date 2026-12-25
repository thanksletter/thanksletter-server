package com.thanksletter.app.test.friend.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.presentation.request.FriendMemoUpdateRequest
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendCommandSnippet.createFriendDeleteHandler
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendCommandSnippet.createFriendMemoDeleteHandler
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendCommandSnippet.createFriendMemoUpdateHandler
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 친구 삭제, 친구 메모 문서화 테스트")
internal class FriendCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val DELETE_PATH = "/api/friends/{friendUserSeq}"
        private const val MEMO_PATH = "/api/friends/{friendUserSeq}/memo"
        private const val FRIEND_USER_SEQ = 2L
        private val MEMO_UPDATE_REQUEST = FriendMemoUpdateRequest(memo = "대학 동기")
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @Test
    @DisplayName(value = "친구 삭제에 성공하면 204 응답을 받는다.")
    fun friendDeleteNoContentDocumentationTest() {
        justRun {
            friendCommandService.deleteFriend(
                tlUser = any(),
                command = any()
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
            friendCommandService.deleteFriend(
                tlUser = any(),
                command = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_NOT_FOUND)

        mockMvc.perform(delete(DELETE_PATH, FRIEND_USER_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createFriendDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구 메모 저장에 성공하면 204 응답을 받는다.")
    fun friendMemoUpdateNoContentDocumentationTest() {
        justRun {
            friendCommandService.updateFriendMemo(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(MEMO_PATH, FRIEND_USER_SEQ)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(MEMO_UPDATE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createFriendMemoUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자의 메모를 저장하면 404 응답을 받는다.")
    fun notFriendMemoUpdateNotFoundDocumentationTest() {
        every {
            friendCommandService.updateFriendMemo(
                tlUser = any(),
                command = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_NOT_FOUND)

        mockMvc.perform(
            put(MEMO_PATH, FRIEND_USER_SEQ)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(MEMO_UPDATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createFriendMemoUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구 메모 삭제에 성공하면 204 응답을 받는다.")
    fun friendMemoDeleteNoContentDocumentationTest() {
        justRun {
            friendCommandService.deleteFriendMemoByFriendUserSeq(
                tlUser = any(),
                friendUserSeq = any()
            )
        }

        mockMvc.perform(delete(MEMO_PATH, FRIEND_USER_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createFriendMemoDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자의 메모를 삭제하면 404 응답을 받는다.")
    fun notFriendMemoDeleteNotFoundDocumentationTest() {
        every {
            friendCommandService.deleteFriendMemoByFriendUserSeq(
                tlUser = any(),
                friendUserSeq = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_NOT_FOUND)

        mockMvc.perform(delete(MEMO_PATH, FRIEND_USER_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createFriendMemoDeleteHandler(identifier = IDENTIFIER))
    }
}
