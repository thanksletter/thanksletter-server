package com.thanksletter.app.test.friend.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object FriendRequestCommandSnippet {

    private const val TAG = "친구"
    private const val CREATE_SUMMARY = "친구 요청 API"
    private const val CREATE_DESCRIPTION = "다른 가입자에게 친구 요청을 보냅니다. 상대가 이미 나에게 요청을 보낸 상태면 즉시 친구가 됩니다."
    private const val ACCEPT_SUMMARY = "친구 요청 수락 API"
    private const val ACCEPT_DESCRIPTION = "받은 친구 요청을 수락합니다. 수락하면 두 사용자가 친구가 됩니다."
    private const val DECLINE_SUMMARY = "친구 요청 거절 API"
    private const val DECLINE_DESCRIPTION = "받은 친구 요청을 거절합니다. 상대에게 별도 알림은 보내지 않습니다."
    private val FRIEND_REQUEST_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("friendRequestSeq").description("친구 요청 식별자")
    private val CREATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("receiverUserSeq").description("요청을 받을 사용자 식별자")
    )

    fun createFriendRequestCreateHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(CREATE_SUMMARY)
                .description(CREATE_DESCRIPTION)
                .requestFields(CREATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }

    fun createFriendRequestAcceptHandler(identifier: String): RestDocumentationResultHandler {
        val handler = createPathOnlyHandler(
            identifier = identifier,
            summary = ACCEPT_SUMMARY,
            description = ACCEPT_DESCRIPTION
        )
        return handler
    }

    fun createFriendRequestDeclineHandler(identifier: String): RestDocumentationResultHandler {
        val handler = createPathOnlyHandler(
            identifier = identifier,
            summary = DECLINE_SUMMARY,
            description = DECLINE_DESCRIPTION
        )
        return handler
    }

    private fun createPathOnlyHandler(
        identifier: String,
        summary: String,
        description: String
    ): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(summary)
                .description(description)
                .pathParameters(FRIEND_REQUEST_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
