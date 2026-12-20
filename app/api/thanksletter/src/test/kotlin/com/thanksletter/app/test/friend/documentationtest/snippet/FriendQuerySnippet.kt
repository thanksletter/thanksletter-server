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
    private const val SUMMARIES_DESCRIPTION = "내 친구 목록을 최근에 친구가 된 순서로 조회합니다. 응답 목록의 마지막 friendSeq 를 index 로 전달하면 다음 페이지를 조회하고, 응답 개수가 limit 보다 적으면 마지막 페이지입니다. 내가 차단한 사용자는 차단을 해제할 때까지 포함하지 않습니다. profileImageUrl 은 직접 등록한 사진, 카카오 프로필 사진 순서로 응답하고, 둘 다 없으면 null 입니다. 직접 등록한 사진의 주소는 10분 동안 사용할 수 있습니다. statusMessage 는 친구의 상태 메시지, memo 는 내가 작성한 친구 메모이며 없으면 null 입니다. 다른 사용자의 친구 목록을 조회하면 두 값은 항상 null 입니다."
    private val SUMMARIES_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("userSeq").description("친구 목록을 조회할 사용자 식별자 (생략하면 내 목록, 다른 사용자는 친구 목록을 공개한 경우만)").optional(),
        parameterWithName("index").description("이전 응답 목록의 마지막 friendSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 친구 수 (1~50, 기본 20)").optional()
    )

    fun createFriendSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SUMMARIES_SUMMARY)
                .description(SUMMARIES_DESCRIPTION)
                .queryParameters(*SUMMARIES_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
