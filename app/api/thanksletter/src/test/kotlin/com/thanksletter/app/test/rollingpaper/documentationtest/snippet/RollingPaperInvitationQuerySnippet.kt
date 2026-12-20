package com.thanksletter.app.test.rollingpaper.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object RollingPaperInvitationQuerySnippet {

    private const val TAG = "롤링 페이퍼"
    private const val RECEIVED_SUMMARY = "받은 롤링 페이퍼 그룹 초대 목록 조회 API"
    private const val RECEIVED_DESCRIPTION = "내가 받은 대기 중인 참여 요청을 최근에 받은 순서로 조회합니다. memberCount 는 현재 함께 쓰기 멤버 수입니다. 응답 목록의 마지막 invitationSeq 를 index 로 전달하면 다음 페이지를 조회하고, 응답 개수가 limit 보다 적으면 마지막 페이지입니다. 삭제된 함께 쓰기와 내가 차단한 사용자의 초대는 포함하지 않습니다."
    private val RECEIVED_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 invitationSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 초대 수 (1~50, 기본 20)").optional()
    )

    fun createReceivedRollingPaperInvitationSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(RECEIVED_SUMMARY)
                .description(RECEIVED_DESCRIPTION)
                .queryParameters(*RECEIVED_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
