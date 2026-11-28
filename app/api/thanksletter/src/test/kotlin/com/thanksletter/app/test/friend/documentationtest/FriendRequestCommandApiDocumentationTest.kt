package com.thanksletter.app.test.friend.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_HANDLED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendRequestFacade
import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.friend.presentation.FriendRequestCommandApi
import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendRequestCommandSnippet.createFriendRequestAcceptHandler
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendRequestCommandSnippet.createFriendRequestCreateHandler
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendRequestCommandSnippet.createFriendRequestDeclineHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [FriendRequestCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        FriendClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 친구 요청, 수락, 거절 문서화 테스트")
internal class FriendRequestCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val CREATE_PATH = "/api/friends/requests"
        private val CREATE_REQUEST = FriendRequestCreateRequest(receiverUserSeq = 2L)
        private const val ACCEPT_PATH = "/api/friends/requests/{friendRequestSeq}/accept"
        private const val DECLINE_PATH = "/api/friends/requests/{friendRequestSeq}/decline"
        private const val FRIEND_REQUEST_SEQ = 1L
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockkBean
    private lateinit var friendRequestFacade: FriendRequestFacade

    @Test
    @DisplayName(value = "친구 요청에 성공하면 201 응답을 받는다.")
    fun friendRequestCreatedDocumentationTest() {
        every {
            friendRequestFacade.createFriendRequest(
                tlUser = any(),
                command = any()
            )
        } returns REQUESTED

        mockMvc.perform(
            post(CREATE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createFriendRequestCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 사용자에게 친구 요청하면 404 응답을 받는다.")
    fun missingUserFriendRequestNotFoundDocumentationTest() {
        every {
            friendRequestFacade.createFriendRequest(
                tlUser = any(),
                command = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_USER_NOT_FOUND)

        mockMvc.perform(
            post(CREATE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createFriendRequestCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 친구이거나 이미 요청을 보낸 사용자에게 요청하면 409 응답을 받는다.")
    fun duplicateFriendRequestConflictDocumentationTest() {
        every {
            friendRequestFacade.createFriendRequest(
                tlUser = any(),
                command = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_ALREADY_SENT)

        mockMvc.perform(
            post(CREATE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createFriendRequestCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "차단한 사용자나 나를 차단한 사용자에게 친구 요청하면 403 응답을 받는다.")
    fun blockedUserFriendRequestForbiddenDocumentationTest() {
        every {
            friendRequestFacade.createFriendRequest(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "친구 요청을 보낼 수 없는 사용자입니다."
        )

        mockMvc.perform(
            post(CREATE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createFriendRequestCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구 요청 수락에 성공하면 204 응답을 받는다.")
    fun friendRequestAcceptNoContentDocumentationTest() {
        justRun {
            friendRequestFacade.acceptFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        }

        mockMvc.perform(post(ACCEPT_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createFriendRequestAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "요청을 받지 않은 사용자가 수락하면 403 응답을 받는다.")
    fun forbiddenFriendRequestAcceptDocumentationTest() {
        every {
            friendRequestFacade.acceptFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "친구 요청을 처리할 권한이 없습니다."
        )

        mockMvc.perform(post(ACCEPT_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isForbidden)
            .andDo(createFriendRequestAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 친구 요청을 수락하면 404 응답을 받는다.")
    fun missingFriendRequestAcceptNotFoundDocumentationTest() {
        every {
            friendRequestFacade.acceptFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_NOT_FOUND)

        mockMvc.perform(post(ACCEPT_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createFriendRequestAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 처리한 친구 요청을 수락하면 409 응답을 받는다.")
    fun handledFriendRequestAcceptConflictDocumentationTest() {
        every {
            friendRequestFacade.acceptFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_ALREADY_HANDLED)

        mockMvc.perform(post(ACCEPT_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isConflict)
            .andDo(createFriendRequestAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구 요청 거절에 성공하면 204 응답을 받는다.")
    fun friendRequestDeclineNoContentDocumentationTest() {
        justRun {
            friendRequestFacade.declineFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        }

        mockMvc.perform(post(DECLINE_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createFriendRequestDeclineHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "요청을 받지 않은 사용자가 거절하면 403 응답을 받는다.")
    fun forbiddenFriendRequestDeclineDocumentationTest() {
        every {
            friendRequestFacade.declineFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "친구 요청을 처리할 권한이 없습니다."
        )

        mockMvc.perform(post(DECLINE_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isForbidden)
            .andDo(createFriendRequestDeclineHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 친구 요청을 거절하면 404 응답을 받는다.")
    fun missingFriendRequestDeclineNotFoundDocumentationTest() {
        every {
            friendRequestFacade.declineFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_NOT_FOUND)

        mockMvc.perform(post(DECLINE_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createFriendRequestDeclineHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 처리한 친구 요청을 거절하면 409 응답을 받는다.")
    fun handledFriendRequestDeclineConflictDocumentationTest() {
        every {
            friendRequestFacade.declineFriendRequest(
                tlUser = any(),
                friendRequestSeq = any()
            )
        } throws FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_ALREADY_HANDLED)

        mockMvc.perform(post(DECLINE_PATH, FRIEND_REQUEST_SEQ))
            .andExpect(status().isConflict)
            .andDo(createFriendRequestDeclineHandler(identifier = IDENTIFIER))
    }
}
