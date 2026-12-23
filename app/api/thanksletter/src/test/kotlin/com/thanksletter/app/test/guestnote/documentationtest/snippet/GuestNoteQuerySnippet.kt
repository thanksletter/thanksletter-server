package com.thanksletter.app.test.guestnote.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object GuestNoteQuerySnippet {

    private const val TAG = "비회원 쪽지"
    private const val PREVIEW_SUMMARY = "비회원 쪽지 미리보기 API"
    private const val PREVIEW_DESCRIPTION = "로그인과 비밀번호 없이 링크 토큰으로 보낸 사람의 닉네임과 프로필 사진 주소만 조회합니다. 카카오톡 공유 미리보기에 사용하며, 본문과 열람 여부, 잠금 여부는 응답하지 않습니다. 프로필 사진은 직접 등록한 사진이 있으면 일정 시간 동안만 유효한 열람 주소를, 없으면 카카오 프로필 사진 주소를 응답합니다. 보낸 사람이 탈퇴했으면 senderNickname 과 senderProfileImageUrl 은 null 입니다. 없거나 열람 기간이 지난 링크는 404를 응답합니다."
    private const val SENT_SUMMARY = "링크로 보낸 쪽지 목록 조회 API"
    private const val SENT_DESCRIPTION = "내가 링크로 보낸 비회원 쪽지를 최근에 보낸 순서로 조회합니다. linkToken 으로 열람 링크를 다시 공유할 수 있습니다. 답장을 받은 쪽지는 보낸 쪽지 목록 조회 API 에서 조회하므로 응답하지 않습니다. 열람 기간이 지났거나 삭제한 쪽지도 응답하지 않습니다. preview 는 본문 앞부분을 최대 40자까지 응답합니다. 비밀번호 설정 여부는 응답하지 않습니다."
    private val CURSOR_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 guestNoteSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 쪽지 수 (1~50, 기본 20)").optional()
    )
    private val LINK_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("linkToken").description("비회원 쪽지 열람 링크 토큰 (영문과 숫자 32자)")

    fun createSentGuestNoteSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SENT_SUMMARY)
                .description(SENT_DESCRIPTION)
                .queryParameters(*CURSOR_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createGuestNotePreviewHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PREVIEW_SUMMARY)
                .description(PREVIEW_DESCRIPTION)
                .pathParameters(LINK_TOKEN_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
