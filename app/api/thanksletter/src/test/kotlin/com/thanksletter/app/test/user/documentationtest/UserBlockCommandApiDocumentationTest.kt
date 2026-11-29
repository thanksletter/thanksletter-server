package com.thanksletter.app.test.user.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_BLOCKED_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_BLOCK_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.UserBlockFacade
import com.thanksletter.app.core.user.presentation.UserBlockCommandApi
import com.thanksletter.app.core.user.presentation.UserClientValidator
import com.thanksletter.app.core.user.presentation.request.UserBlockCreateRequest
import com.thanksletter.app.test.user.documentationtest.snippet.UserBlockCommandSnippet.createUserBlockHandler
import com.thanksletter.app.test.user.documentationtest.snippet.UserBlockCommandSnippet.createUserUnblockHandler
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [UserBlockCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        UserClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 사용자 차단, 차단 해제 문서화 테스트")
internal class UserBlockCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val BLOCK_PATH = "/api/users/blocks"
        private const val UNBLOCK_PATH = "/api/users/blocks/{blockedUserSeq}"
        private const val BLOCKED_USER_SEQ = 2L
        private val BLOCK_REQUEST = UserBlockCreateRequest(blockedUserSeq = 2L)
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockkBean
    private lateinit var userBlockFacade: UserBlockFacade

    @Test
    @DisplayName(value = "사용자 차단에 성공하면 204 응답을 받는다.")
    fun userBlockNoContentDocumentationTest() {
        justRun {
            userBlockFacade.blockUser(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            post(BLOCK_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(BLOCK_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createUserBlockHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 사용자를 차단하면 404 응답을 받는다.")
    fun missingUserBlockNotFoundDocumentationTest() {
        every {
            userBlockFacade.blockUser(
                tlUser = any(),
                command = any()
            )
        } throws UserTypeException.from(codeAndMessage = USER_NOT_FOUND)

        mockMvc.perform(
            post(BLOCK_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(BLOCK_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createUserBlockHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 차단한 사용자를 다시 차단하면 409 응답을 받는다.")
    fun alreadyBlockedUserBlockConflictDocumentationTest() {
        every {
            userBlockFacade.blockUser(
                tlUser = any(),
                command = any()
            )
        } throws UserTypeException.from(codeAndMessage = ALREADY_BLOCKED_USER)

        mockMvc.perform(
            post(BLOCK_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(BLOCK_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createUserBlockHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "차단 해제에 성공하면 204 응답을 받는다.")
    fun userUnblockNoContentDocumentationTest() {
        justRun {
            userBlockFacade.unblockUserByBlockedUserSeq(
                tlUser = any(),
                blockedUserSeq = any()
            )
        }

        mockMvc.perform(delete(UNBLOCK_PATH, BLOCKED_USER_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createUserUnblockHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "차단하지 않은 사용자의 차단을 해제하면 404 응답을 받는다.")
    fun notBlockedUserUnblockNotFoundDocumentationTest() {
        every {
            userBlockFacade.unblockUserByBlockedUserSeq(
                tlUser = any(),
                blockedUserSeq = any()
            )
        } throws UserTypeException.from(codeAndMessage = USER_BLOCK_NOT_FOUND)

        mockMvc.perform(delete(UNBLOCK_PATH, BLOCKED_USER_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createUserUnblockHandler(identifier = IDENTIFIER))
    }
}
