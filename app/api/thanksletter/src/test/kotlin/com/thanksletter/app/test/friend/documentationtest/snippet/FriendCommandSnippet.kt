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

object FriendCommandSnippet {

    private const val TAG = "친구"
    private const val DELETE_SUMMARY = "친구 삭제 API"
    private const val DELETE_DESCRIPTION = "친구를 삭제합니다. 양쪽 친구 목록에서 모두 사라지고, 상대에게 별도로 알리지 않습니다."
    private const val MEMO_UPDATE_SUMMARY = "친구 메모 저장 API"
    private const val MEMO_UPDATE_DESCRIPTION = "친구에 대한 메모를 저장합니다. 메모는 나만 조회할 수 있으며 앞뒤 공백은 제거하고 저장합니다. 친구를 삭제하면 메모도 삭제됩니다."
    private val MEMO_UPDATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("memo").description("친구 메모 (1자 이상 30자 이하)")
    )
    private const val MEMO_DELETE_SUMMARY = "친구 메모 삭제 API"
    private const val MEMO_DELETE_DESCRIPTION = "친구에 대한 메모를 삭제합니다. 저장한 메모가 없어도 성공으로 응답합니다."
    private val FRIEND_USER_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("friendUserSeq").description("친구 사용자 식별자")

    fun createFriendDeleteHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DELETE_SUMMARY)
                .description(DELETE_DESCRIPTION)
                .pathParameters(FRIEND_USER_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createFriendMemoUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(MEMO_UPDATE_SUMMARY)
                .description(MEMO_UPDATE_DESCRIPTION)
                .pathParameters(FRIEND_USER_SEQ_PATH_PARAMETER)
                .requestFields(MEMO_UPDATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createFriendMemoDeleteHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(MEMO_DELETE_SUMMARY)
                .description(MEMO_DELETE_DESCRIPTION)
                .pathParameters(FRIEND_USER_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
