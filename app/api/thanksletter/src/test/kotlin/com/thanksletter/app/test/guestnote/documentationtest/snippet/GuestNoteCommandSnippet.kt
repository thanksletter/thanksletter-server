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
    private const val SEND_DESCRIPTION = "비회원에게 보낼 쪽지를 작성합니다. 열람 비밀번호는 선택 사항입니다. 응답의 linkToken 으로 열람 링크를 만들고, 링크는 보낸 사람이 받는 사람에게 전달하고, 비밀번호를 설정했으면 비밀번호를 별도로 전달합니다. 링크는 작성한 지 30일 동안 유효합니다. 비밀번호는 해시로만 저장하고 다시 조회할 수 없습니다. 사진은 쪽지 사진 업로드 주소 발급 API 로 업로드를 마친 fileId 를 최대 3개까지 보낸 순서대로 첨부합니다. draftId 를 함께 보내면 임시 저장한 사진을 비회원 쪽지에 첨부하고 임시 저장을 삭제합니다. 같은 draftId 로 다시 요청하면 새로 생성하지 않고 처음 생성한 링크와 만료 시각을 응답하며, 본문, 서명, 비밀번호, 사진은 마지막 요청으로 변경합니다. 비밀번호를 생략해 다시 요청하면 기존 비밀번호를 삭제합니다. 이미 받은 사람이 답장하기를 한 쪽지는 409, 만료된 쪽지는 410을 응답합니다."
    private const val OPEN_SUMMARY = "비회원 쪽지 열람 API"
    private const val OPEN_DESCRIPTION = "로그인 없이 링크 토큰으로 비회원 쪽지를 열람합니다. 비밀번호를 설정한 쪽지는 비밀번호가 필요하며, 비밀번호 없이 요청하면 403을 응답하고 실패 횟수는 늘지 않습니다. 열람은 횟수 제한 없이 링크가 유효한 30일 동안 할 수 있습니다. 비밀번호를 5번 틀리면 30분 동안 열람할 수 없으며 이때 429를 응답합니다. 만료된 링크는 410, 없는 링크는 404, 틀린 비밀번호는 403을 응답합니다. 보낸 사람이 탈퇴했으면 senderNickname 은 null 입니다. photos 의 url 은 일정 시간 동안만 유효한 사진 열람 주소입니다."
    private const val ACCEPT_SUMMARY = "비회원 쪽지 답장하기 API"
    private const val ACCEPT_DESCRIPTION = "로그인한 사용자가 링크 토큰으로 비회원 쪽지에 답장하기를 합니다. 열람 링크를 친구 초대로 보아 보낸 사람과 즉시 친구가 되고, 쪽지는 사진과 함께 받은 쪽지함으로 이관됩니다. 응답의 noteSeq 는 받은 쪽지함의 새 쪽지 식별자이며, 같은 사용자가 다시 요청하면 같은 값을 응답합니다. 비밀번호 확인과 잠금은 열람 API 와 같습니다. 틀린 비밀번호는 403, 없는 링크는 404, 만료된 링크는 410, 잠긴 쪽지는 429를 응답합니다. 보낸 사람 본인은 403, 이미 다른 사용자가 받은 쪽지는 409를 응답합니다. 차단 관계이거나 보낸 사람이 탈퇴했으면 이관하지 않고 친구 관련 오류를 응답합니다. 보낸 사람이 탈퇴했으면 이미 받은 쪽지의 senderNickname 은 null 입니다."
    private const val DELETE_SUMMARY = "링크로 보낸 쪽지 삭제 API"
    private const val DELETE_DESCRIPTION = "내가 링크로 보낸 비회원 쪽지를 사진과 함께 영구 삭제합니다. 삭제하면 링크를 받은 사람도 더 이상 열람하거나 답장할 수 없으며 복구할 수 없습니다. 열람 기간이 지난 쪽지도 삭제할 수 있습니다. 없거나 이미 삭제한 쪽지, 다른 사용자가 보낸 쪽지는 404를 응답합니다. 받은 사람이 이미 답장하기를 한 쪽지는 409를 응답합니다."
    private val GUEST_NOTE_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("guestNoteSeq").description("비회원 쪽지 식별자 (링크로 보낸 쪽지 목록 조회 API 의 guestNoteSeq)")
    private val LINK_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("linkToken").description("비회원 쪽지 열람 링크 토큰 (영문과 숫자 32자)")
    private val OPEN_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("password").description("열람 비밀번호 (4~20자, 공백 사용 불가). 비밀번호가 없는 쪽지는 생략할 수 있습니다.").optional()
    )
    private val ACCEPT_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("password").description("열람 비밀번호 (4~20자, 공백 사용 불가). 비밀번호가 없는 쪽지는 생략할 수 있습니다.").optional()
    )
    private val SEND_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("content").description("쪽지 본문 (1~1,000자)"),
        fieldWithPath("signature").description("보낸 사람 서명, \"드림\" 제외 (1~10자)"),
        fieldWithPath("password").description("열람 비밀번호 (4~20자, 공백 사용 불가). 생략하면 비밀번호 없이 열람합니다.").optional(),
        fieldWithPath("fileIds").description("첨부할 사진의 fileId 목록 (최대 3개, 업로드 완료 후)").optional(),
        fieldWithPath("draftId").description("작성 중인 쪽지의 UUID. 다시 요청할 때 같은 값을 사용하면 쪽지를 중복으로 생성하지 않습니다. 생략하면 기존 임시 저장을 유지하고 항상 새로 생성합니다.").optional()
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

    fun createSentGuestNoteDeleteHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DELETE_SUMMARY)
                .description(DELETE_DESCRIPTION)
                .pathParameters(GUEST_NOTE_SEQ_PATH_PARAMETER),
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

    fun createGuestNoteAcceptHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(ACCEPT_SUMMARY)
                .description(ACCEPT_DESCRIPTION)
                .pathParameters(LINK_TOKEN_PATH_PARAMETER)
                .requestFields(ACCEPT_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
