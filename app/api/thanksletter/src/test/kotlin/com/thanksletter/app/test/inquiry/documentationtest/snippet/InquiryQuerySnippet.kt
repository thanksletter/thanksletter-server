package com.thanksletter.app.test.inquiry.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object InquiryQuerySnippet {

    private const val TAG = "문의"
    private const val SUMMARIES_SUMMARY = "내 문의 목록 조회 API"
    private const val SUMMARIES_DESCRIPTION = "내가 등록한 문의를 최신순으로 조회합니다. 다른 사용자의 문의는 조회되지 않습니다. answered 는 답변 완료 여부이고, answeredAt 은 답변 전에는 null 입니다. 다음 페이지는 응답 목록의 마지막 inquirySeq 를 index 로 보내 조회합니다."
    private val CURSOR_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 inquirySeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 문의 수 (1~50, 기본 20)").optional()
    )
    private const val DETAIL_SUMMARY = "내 문의 상세 조회 API"
    private const val DETAIL_DESCRIPTION = "내가 등록한 문의의 내용, 첨부 사진, 답변을 조회합니다. 사진 보기 주소는 10분 동안 유효합니다. 답변 전에는 answer 가 null 입니다. 내가 등록하지 않았거나 없는 문의이면 404를 반환합니다."
    private val INQUIRY_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("inquirySeq").description("문의 식별자")

    fun createInquirySummariesHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SUMMARIES_SUMMARY)
                .description(SUMMARIES_DESCRIPTION)
                .queryParameters(*CURSOR_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createInquiryDetailHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DETAIL_SUMMARY)
                .description(DETAIL_DESCRIPTION)
                .pathParameters(INQUIRY_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
