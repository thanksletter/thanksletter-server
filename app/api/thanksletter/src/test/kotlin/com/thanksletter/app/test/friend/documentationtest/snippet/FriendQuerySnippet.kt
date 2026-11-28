package com.thanksletter.app.test.friend.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object FriendQuerySnippet {

    private const val TAG = "친구"
    private const val SUMMARIES_SUMMARY = "친구 목록 조회 API"
    private const val SUMMARIES_DESCRIPTION = "내 친구 목록을 최근에 친구가 된 순서로 조회합니다. 응답의 nextCursor 를 cursor 로 전달하면 다음 페이지를 조회하고, nextCursor 가 null 이면 마지막 페이지입니다."
    private val SUMMARIES_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("cursor").description("이전 응답의 nextCursor (첫 페이지는 생략)").optional(),
        parameterWithName("size").description("한 번에 조회할 친구 수 (1~50, 기본 20)").optional()
    )

    fun createFriendSummariesHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SUMMARIES_SUMMARY)
                .description(SUMMARIES_DESCRIPTION)
                .queryParameters(*SUMMARIES_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
