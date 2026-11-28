package com.thanksletter.app.test.friend.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object FriendCommandSnippet {

    private const val TAG = "친구"
    private const val DELETE_SUMMARY = "친구 삭제 API"
    private const val DELETE_DESCRIPTION = "친구를 삭제합니다. 양쪽 친구 목록에서 모두 사라지고, 상대에게 별도로 알리지 않습니다."
    private val FRIEND_USER_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("friendUserSeq").description("친구 사용자 식별자")

    fun createFriendDeleteHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DELETE_SUMMARY)
                .description(DELETE_DESCRIPTION)
                .pathParameters(FRIEND_USER_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
