package com.thanksletter.app.test.friend.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendRequestFacade
import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.friend.presentation.FriendRequestCommandApi
import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.app.test.friend.documentationtest.snippet.FriendRequestCommandSnippet.createFriendRequestCreateHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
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
@DisplayName(value = "[DocumentationTest] 친구 요청 문서화 테스트")
internal class FriendRequestCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val CREATE_PATH = "/api/friends/requests"
        private val CREATE_REQUEST = FriendRequestCreateRequest(receiverUserSeq = 2L)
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
}
