package com.thanksletter.app.test.guestnote.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object GuestNoteCommandSnippet {

    private const val TAG = "비회원 쪽지"
    private const val SEND_SUMMARY = "비회원 쪽지 작성 API"
    private const val SEND_DESCRIPTION = "비회원에게 보낼 쪽지를 작성하고 열람 비밀번호를 설정합니다. 응답의 linkToken 으로 열람 링크를 만들고, 링크와 비밀번호는 보낸 사람이 받는 사람에게 따로 전달합니다. 링크는 작성한 지 30일 동안 유효합니다. 비밀번호는 해시로만 저장하고 다시 조회할 수 없습니다. 사진은 쪽지 사진 업로드 주소 발급 API 로 업로드를 마친 fileId 를 최대 3개까지 보낸 순서대로 첨부합니다."
    private const val OPEN_SUMMARY = "비회원 쪽지 열람 API"
    private const val OPEN_DESCRIPTION = "로그인 없이 링크 토큰과 비밀번호로 비회원 쪽지를 열람합니다. 열람은 횟수 제한 없이 링크가 유효한 30일 동안 할 수 있습니다. 비밀번호를 5번 틀리면 30분 동안 열람할 수 없으며 이때 429를 응답합니다. 만료된 링크는 410, 없는 링크는 404, 틀린 비밀번호는 403을 응답합니다. 보낸 사람이 탈퇴했으면 senderNickname 은 null 입니다. photos 의 url 은 일정 시간 동안만 유효한 사진 열람 주소입니다."
    private val LINK_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("linkToken").description("비회원 쪽지 열람 링크 토큰 (영문과 숫자 32자)")
    private val OPEN_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("password").description("열람 비밀번호 (4~20자, 공백 사용 불가)")
    )
    private val SEND_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("content").description("쪽지 본문 (1~1,000자)"),
        fieldWithPath("signature").description("보낸 사람 서명, \"드림\" 제외 (1~10자)"),
        fieldWithPath("password").description("열람 비밀번호 (4~20자, 공백 사용 불가)"),
        fieldWithPath("fileIds").description("첨부할 사진의 fileId 목록 (최대 3개, 업로드 완료 후)").optional()
    )

    fun createGuestNoteSendHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SEND_SUMMARY)
                .description(SEND_DESCRIPTION)
                .requestFields(SEND_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createGuestNoteOpenHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(OPEN_SUMMARY)
                .description(OPEN_DESCRIPTION)
                .pathParameters(LINK_TOKEN_PATH_PARAMETER)
                .requestFields(OPEN_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
