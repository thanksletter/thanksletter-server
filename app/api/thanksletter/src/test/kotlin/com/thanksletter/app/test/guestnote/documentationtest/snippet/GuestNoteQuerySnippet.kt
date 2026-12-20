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
    private val LINK_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("linkToken").description("비회원 쪽지 열람 링크 토큰 (영문과 숫자 32자)")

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
