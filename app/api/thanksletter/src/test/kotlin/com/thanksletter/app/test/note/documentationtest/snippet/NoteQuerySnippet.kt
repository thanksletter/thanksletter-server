package com.thanksletter.app.test.note.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object NoteQuerySnippet {

    private const val TAG = "쪽지"
    private const val RECEIVED_SUMMARY = "받은 쪽지 목록 조회 API"
    private const val RECEIVED_DESCRIPTION = "내가 받은 쪽지를 최근에 받은 순서로 조회합니다. status 는 NEW(읽지 않았고 받은 지 7일 이내), UNREAD(읽지 않았고 7일 지남), READ(읽음) 중 하나입니다. 보낸 사람이 탈퇴했으면 senderNickname 은 null 입니다. 내가 차단한 사람이 보낸 쪽지는 차단을 해제할 때까지 조회하지 않습니다."
    private val CURSOR_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 noteSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 쪽지 수 (1~50, 기본 20)").optional()
    )

    fun createReceivedNoteSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return createCursorHandler(
            identifier = identifier,
            summary = RECEIVED_SUMMARY,
            description = RECEIVED_DESCRIPTION
        )
    }

    private fun createCursorHandler(
        identifier: String,
        summary: String,
        description: String
    ): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(summary)
                .description(description)
                .queryParameters(*CURSOR_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
