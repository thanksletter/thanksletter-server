package com.thanksletter.app.test.user.documentationtest.snippet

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

object UserBlockCommandSnippet {

    private const val TAG = "차단"
    private const val BLOCK_SUMMARY = "사용자 차단 API"
    private const val BLOCK_DESCRIPTION = "다른 사용자를 차단합니다. 친구 관계와 친구 요청은 그대로 두고, 차단한 사용자는 내 친구 목록·받은 친구 요청·받은 쪽지에서 보이지 않습니다. 상대에게는 차단 사실을 알리지 않습니다."
    private const val UNBLOCK_SUMMARY = "사용자 차단 해제 API"
    private const val UNBLOCK_DESCRIPTION = "차단한 사용자의 차단을 해제합니다. 친구 목록·받은 친구 요청·받은 쪽지에 다시 보입니다."
    private val BLOCKED_USER_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("blockedUserSeq").description("차단을 해제할 사용자 식별자")
    private val BLOCK_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("blockedUserSeq").description("차단할 사용자 식별자")
    )

    fun createUserBlockHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(BLOCK_SUMMARY)
                .description(BLOCK_DESCRIPTION)
                .requestFields(BLOCK_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createUserUnblockHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(UNBLOCK_SUMMARY)
                .description(UNBLOCK_DESCRIPTION)
                .pathParameters(BLOCKED_USER_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
