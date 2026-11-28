package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object UserBlockQuerySnippet {

    private const val TAG = "차단"
    private const val SUMMARIES_SUMMARY = "차단 목록 조회 API"
    private const val SUMMARIES_DESCRIPTION = "내가 차단한 사용자 목록을 최근에 차단한 순서로 조회합니다. 응답 목록의 마지막 userBlockSeq 를 index 로 전달하면 다음 페이지를 조회하고, 응답 개수가 limit 보다 적으면 마지막 페이지입니다."
    private val SUMMARIES_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 userBlockSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 차단 사용자 수 (1~50, 기본 20)").optional()
    )

    fun createUserBlockSummariesHandler(identifier: String): RestDocumentationResultHandler {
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
