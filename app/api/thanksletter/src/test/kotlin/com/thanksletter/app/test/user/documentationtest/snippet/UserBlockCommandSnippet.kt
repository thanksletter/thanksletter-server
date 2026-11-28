package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath

object UserBlockCommandSnippet {

    private const val TAG = "차단"
    private const val BLOCK_SUMMARY = "사용자 차단 API"
    private const val BLOCK_DESCRIPTION = "다른 사용자를 차단합니다. 친구였으면 친구 관계를 삭제하고, 서로 대기 중인 친구 요청은 거절 상태로 변경합니다."
    private val BLOCK_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("blockedUserSeq").description("차단할 사용자 식별자")
    )

    fun createUserBlockHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(BLOCK_SUMMARY)
                .description(BLOCK_DESCRIPTION)
                .requestFields(BLOCK_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
