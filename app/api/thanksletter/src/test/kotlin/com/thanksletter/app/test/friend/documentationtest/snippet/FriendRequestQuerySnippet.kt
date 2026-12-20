package com.thanksletter.app.test.friend.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object FriendRequestQuerySnippet {

    private const val TAG = "친구"
    private const val RECEIVED_SUMMARY = "받은 친구 요청 목록 조회 API"
    private const val RECEIVED_DESCRIPTION = "내가 받은 대기 중인 친구 요청을 최근에 받은 순서로 조회합니다. 응답 목록의 마지막 friendRequestSeq 를 index 로 전달하면 다음 페이지를 조회하고, 응답 개수가 limit 보다 적으면 마지막 페이지입니다. 내가 차단한 사용자는 차단을 해제할 때까지 포함하지 않습니다. profileImageUrl 은 직접 등록한 사진, 카카오 프로필 사진 순서로 응답하고, 둘 다 없으면 null 입니다. 직접 등록한 사진의 주소는 10분 동안 사용할 수 있습니다."
    private const val SENT_SUMMARY = "보낸 친구 요청 목록 조회 API"
    private const val SENT_DESCRIPTION = "내가 보낸 대기 중인 친구 요청을 최근에 보낸 순서로 조회합니다. userSeq 와 nickname 은 요청받은 사용자입니다. 응답 목록의 마지막 friendRequestSeq 를 index 로 전달하면 다음 페이지를 조회하고, 응답 개수가 limit 보다 적으면 마지막 페이지입니다. profileImageUrl 은 직접 등록한 사진, 카카오 프로필 사진 순서로 응답하고, 둘 다 없으면 null 입니다. 직접 등록한 사진의 주소는 10분 동안 사용할 수 있습니다."
    private val RECEIVED_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 friendRequestSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 요청 수 (1~50, 기본 20)").optional()
    )

    fun createReceivedFriendRequestSummariesHandler(identifier: String): RestDocumentationResultHandler {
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

    fun createSentFriendRequestSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SENT_SUMMARY)
                .description(SENT_DESCRIPTION)
                .queryParameters(*RECEIVED_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
