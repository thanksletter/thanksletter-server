package com.thanksletter.app.test.note.documentationtest.snippet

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

object NoteCommandSnippet {

    private const val TAG = "쪽지"
    private const val SEND_SUMMARY = "쪽지 발송 API"
    private const val SEND_DESCRIPTION = "친구에게 쪽지를 보냅니다. 친구가 아니면 보낼 수 없고, 차단하면 친구 관계가 삭제되어 보낼 수 없습니다."
    private const val READ_SUMMARY = "받은 쪽지 읽음 처리 API"
    private const val READ_DESCRIPTION = "받은 쪽지를 화면에 보여 준 뒤 읽음으로 처리합니다. 처음 읽은 시각만 초 단위로 저장하고, 이미 읽은 쪽지는 처음 읽은 시각을 유지합니다. 받은 사람이 아니거나 내가 차단한 사람이 보낸 쪽지이면 쪽지를 찾을 수 없다고 응답합니다."
    private val NOTE_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("noteSeq").description("쪽지 식별자")
    private const val REMOVE_SUMMARY = "받은 쪽지 삭제 API"
    private const val REMOVE_DESCRIPTION = "받은 쪽지를 한 번에 1~50개 삭제합니다. 삭제한 쪽지는 휴지통으로 옮겨 30일 동안 보관합니다. 내가 받지 않은 쪽지나 내가 차단한 사람이 보낸 쪽지가 하나라도 섞여 있으면 하나도 삭제하지 않습니다."
    private const val RESTORE_SUMMARY = "휴지통 쪽지 복원 API"
    private const val RESTORE_DESCRIPTION = "휴지통에 있는 쪽지를 한 번에 1~50개 받은 쪽지 목록으로 복원합니다. 이미 복원한 쪽지가 섞여 있어도 성공으로 응답하므로 같은 요청을 다시 전송해도 됩니다. 내가 받지 않은 쪽지나 휴지통으로 옮긴 지 30일이 지난 쪽지가 하나라도 섞여 있으면 하나도 복원하지 않습니다."
    private const val DELETE_SUMMARY = "휴지통 쪽지 영구 삭제 API"
    private const val DELETE_DESCRIPTION = "휴지통에 있는 쪽지를 한 번에 1~50개 영구 삭제합니다. 영구 삭제한 쪽지는 복원할 수 없고 받은 사람에게 보이지 않으며, 보낸 사람의 보낸 쪽지 목록에는 계속 보입니다. 이미 영구 삭제한 쪽지가 섞여 있어도 성공으로 응답하므로 같은 요청을 다시 전송해도 됩니다. 휴지통에 없거나 휴지통으로 옮긴 지 30일이 지난 쪽지가 섞여 있으면 하나도 삭제하지 않습니다."
    private const val EMPTY_TRASH_SUMMARY = "휴지통 비우기 API"
    private const val EMPTY_TRASH_DESCRIPTION = "휴지통 목록에 보이는 쪽지를 모두 영구 삭제합니다. 내가 차단한 사람이 보낸 쪽지는 휴지통 목록에 보이지 않으므로 삭제하지 않습니다. 휴지통이 비어 있어도 성공으로 응답합니다."
    private val SEND_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("recipientUserSeq").description("쪽지를 받을 친구의 사용자 식별자"),
        fieldWithPath("content").description("쪽지 본문 (1~1,000자)"),
        fieldWithPath("signature").description("보낸 사람 서명, \"드림\" 제외 (1~10자)")
    )
    private val NOTE_SEQS_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("noteSeqs").description("쪽지 식별자 목록 (1~50개)")
    )

    fun createNoteSendHandler(identifier: String): RestDocumentationResultHandler {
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

    fun createReceivedNoteReadHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(READ_SUMMARY)
                .description(READ_DESCRIPTION)
                .pathParameters(NOTE_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createReceivedNoteRemoveHandler(identifier: String): RestDocumentationResultHandler {
        return createNoteSeqsHandler(
            identifier = identifier,
            summary = REMOVE_SUMMARY,
            description = REMOVE_DESCRIPTION
        )
    }

    fun createNoteRestoreHandler(identifier: String): RestDocumentationResultHandler {
        return createNoteSeqsHandler(
            identifier = identifier,
            summary = RESTORE_SUMMARY,
            description = RESTORE_DESCRIPTION
        )
    }

    fun createNotePermanentDeleteHandler(identifier: String): RestDocumentationResultHandler {
        return createNoteSeqsHandler(
            identifier = identifier,
            summary = DELETE_SUMMARY,
            description = DELETE_DESCRIPTION
        )
    }

    fun createEmptyTrashHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(EMPTY_TRASH_SUMMARY)
                .description(EMPTY_TRASH_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    private fun createNoteSeqsHandler(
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
                .requestFields(NOTE_SEQS_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
