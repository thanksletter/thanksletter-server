package com.thanksletter.app.test.note.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath

object NoteCommandSnippet {

    private const val TAG = "쪽지"
    private const val SEND_SUMMARY = "쪽지 발송 API"
    private const val SEND_DESCRIPTION = "친구에게 쪽지를 보냅니다. 친구가 아니면 보낼 수 없고, 차단하면 친구 관계가 삭제되어 보낼 수 없습니다."
    private val SEND_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("recipientUserSeq").description("쪽지를 받을 친구의 사용자 식별자"),
        fieldWithPath("content").description("쪽지 본문 (1~1,000자)"),
        fieldWithPath("signature").description("보낸 사람 서명, \"드림\" 제외 (1~10자)")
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
}
