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
    private const val SENT_SUMMARY = "보낸 쪽지 목록 조회 API"
    private const val SENT_DESCRIPTION = "내가 보낸 쪽지를 최근에 보낸 순서로 조회합니다. readAt 이 null 이면 받은 사람이 아직 읽지 않은 쪽지입니다. 받은 사람이 휴지통으로 옮기거나 삭제해도 계속 조회됩니다. 받은 사람이 탈퇴했으면 recipientNickname 은 null 입니다. 내가 차단한 사람에게 보낸 쪽지는 차단을 해제할 때까지 조회하지 않습니다."
    private const val RECEIVED_SEARCH_SUMMARY = "받은 쪽지 검색 API"
    private const val RECEIVED_SEARCH_DESCRIPTION = "내가 받은 쪽지 중 본문 전체, 보낸 사람 닉네임, 서명에 검색어가 포함된 쪽지를 최근에 받은 순서로 조회합니다. 응답 형식과 조회 대상은 받은 쪽지 목록 조회 API 와 같습니다. 영문 대소문자는 구분하지 않습니다. 검색어가 없거나 50자를 넘으면 400으로 응답합니다."
    private const val SENT_SEARCH_SUMMARY = "보낸 쪽지 검색 API"
    private const val SENT_SEARCH_DESCRIPTION = "내가 보낸 쪽지 중 본문 전체, 받은 사람 닉네임, 서명에 검색어가 포함된 쪽지를 최근에 보낸 순서로 조회합니다. 응답 형식과 조회 대상은 보낸 쪽지 목록 조회 API 와 같습니다. 영문 대소문자는 구분하지 않습니다. 검색어가 없거나 50자를 넘으면 400으로 응답합니다."
    private const val TRASH_SUMMARY = "휴지통 쪽지 목록 조회 API"
    private const val TRASH_DESCRIPTION = "휴지통으로 옮긴 받은 쪽지와 보낸 쪽지를 최근 순서로 함께 조회합니다. sent가 true이면 내가 보낸 쪽지입니다. permanentDeleteAt 은 휴지통으로 옮긴 지 30일이 되는 영구 삭제 예정 시각이며, 휴지통으로 옮긴 지 30일이 지난 쪽지는 조회하지 않습니다. 내가 차단한 사람과 주고받은 쪽지는 차단을 해제할 때까지 조회하지 않습니다."
    private const val DETAIL_SUMMARY = "받은 쪽지 상세 조회 API"
    private const val DETAIL_DESCRIPTION = "받은 쪽지 하나를 조회합니다. 조회만 하고 읽음으로 처리하지 않으며, 읽음 처리는 받은 쪽지 읽음 처리 API로 요청합니다. 받은 사람이 아니거나 내가 차단한 사람이 보낸 쪽지이면 쪽지를 찾을 수 없다고 응답합니다."
    private const val SENT_DETAIL_SUMMARY = "보낸 쪽지 상세 조회 API"
    private const val SENT_DETAIL_DESCRIPTION = "내가 보낸 쪽지 하나의 본문, 서명, 사진을 조회합니다. readAt 이 null 이면 받은 사람이 아직 읽지 않은 쪽지입니다. 받은 사람이 휴지통으로 옮기거나 삭제하거나 신고해도 계속 조회됩니다. 받은 사람이 탈퇴했으면 recipientNickname 은 null 입니다. 내가 보낸 쪽지가 아니거나 내가 차단한 사람에게 보낸 쪽지이면 쪽지를 찾을 수 없다고 응답합니다."
    private const val DRAFT_SUMMARY = "임시 저장한 쪽지 조회 API"
    private const val DRAFT_DESCRIPTION = "쪽지 작성 화면에서 이어서 작성할 수 있도록 임시 저장한 쪽지를 조회합니다. draftId로 임시 저장 쪽지 하나를 조회하며, 이어서 저장하거나 발송할 때 같은 draftId를 사용합니다. draftId 형식이 올바르지 않으면 400, 없거나 다른 사용자의 임시 저장이거나 저장한 지 90일이 지났으면 404로 응답합니다. 현재 친구가 아니거나 내가 차단한 친구라면 받는 사람 번호와 이름은 null입니다."
    private const val DRAFT_SUMMARIES_SUMMARY = "임시 저장한 쪽지 목록 조회 API"
    private const val DRAFT_SUMMARIES_DESCRIPTION = "내가 임시 저장한 쪽지를 최근에 저장한 순서로 모두 조회합니다. 임시 저장은 회원마다 최대 20개이므로 페이지로 나누지 않습니다. 이어서 쓰거나 발송할 때 draftId를 사용합니다. 저장한 지 90일이 지난 임시 저장은 조회하지 않습니다. 현재 친구가 아니거나 내가 차단한 친구라면 받는 사람 번호와 이름은 null입니다."
    private val DRAFT_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("draftId").description("작성 시작 시 생성한 쪽지 식별자 (UUID)")
    private val NOTE_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("noteSeq").description("쪽지 식별자")
    private val CURSOR_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 noteSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 쪽지 수 (1~50, 기본 20)").optional()
    )
    private val SEARCH_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("keyword").description("검색어 (앞뒤 공백 제외 1~50자)")
    ) + CURSOR_QUERY_PARAMETERS

    fun createReceivedNoteSearchHandler(identifier: String): RestDocumentationResultHandler {
        return createCursorHandler(
            identifier = identifier,
            summary = RECEIVED_SEARCH_SUMMARY,
            description = RECEIVED_SEARCH_DESCRIPTION,
            queryParameters = SEARCH_QUERY_PARAMETERS
        )
    }

    fun createSentNoteSearchHandler(identifier: String): RestDocumentationResultHandler {
        return createCursorHandler(
            identifier = identifier,
            summary = SENT_SEARCH_SUMMARY,
            description = SENT_SEARCH_DESCRIPTION,
            queryParameters = SEARCH_QUERY_PARAMETERS
        )
    }

    fun createReceivedNoteSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return createCursorHandler(
            identifier = identifier,
            summary = RECEIVED_SUMMARY,
            description = RECEIVED_DESCRIPTION
        )
    }

    fun createSentNoteSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return createCursorHandler(
            identifier = identifier,
            summary = SENT_SUMMARY,
            description = SENT_DESCRIPTION
        )
    }

    fun createTrashNoteSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return createCursorHandler(
            identifier = identifier,
            summary = TRASH_SUMMARY,
            description = TRASH_DESCRIPTION
        )
    }

    fun createTrashNoteCountHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary("휴지통 쪽지 전체 개수 조회 API")
                .description("휴지통 목록에 표시되는 내 쪽지의 전체 개수를 data.totalCount로 반환합니다."),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createUnreadReceivedNoteCountHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary("안 읽은 받은 쪽지 개수 조회 API")
                .description("받은 쪽지 목록에 표시되는 쪽지 중 아직 읽지 않은 쪽지의 전체 개수를 data.unreadCount로 반환합니다."),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createNoteDraftHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DRAFT_SUMMARY)
                .description(DRAFT_DESCRIPTION)
                .pathParameters(DRAFT_ID_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createNoteDraftSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DRAFT_SUMMARIES_SUMMARY)
                .description(DRAFT_SUMMARIES_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createReceivedNoteDetailHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DETAIL_SUMMARY)
                .description(DETAIL_DESCRIPTION)
                .pathParameters(NOTE_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createSentNoteDetailHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SENT_DETAIL_SUMMARY)
                .description(SENT_DETAIL_DESCRIPTION)
                .pathParameters(NOTE_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    private fun createCursorHandler(
        identifier: String,
        summary: String,
        description: String,
        queryParameters: List<ParameterDescriptor> = CURSOR_QUERY_PARAMETERS
    ): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(summary)
                .description(description)
                .queryParameters(*queryParameters.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
