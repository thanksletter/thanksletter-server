package com.thanksletter.app.test.rollingpaper.documentationtest.snippet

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

object RollingPaperInvitationCommandSnippet {

    private const val TAG = "롤링 페이퍼"
    private const val CREATE_SUMMARY = "롤링 페이퍼 그룹 초대 API"
    private const val CREATE_DESCRIPTION = "함께 쓰기 멤버가 친구에게 참여 요청을 보냅니다. 초대받은 친구가 승인해야 멤버로 참여합니다. 내가 차단한 친구는 초대할 수 없습니다. 거절하거나 취소된 친구와 나간 멤버는 다시 초대할 수 있습니다. 내보낸 멤버는 함께 쓰기를 만든 사용자만 다시 초대할 수 있습니다."
    private const val ACCEPT_SUMMARY = "롤링 페이퍼 그룹 초대 승인 API"
    private const val ACCEPT_DESCRIPTION = "내가 받은 대기 중인 참여 요청을 승인합니다. 승인하면 함께 쓰기 멤버로 참여합니다. 나갔던 함께 쓰기라면 다시 멤버로 참여합니다."
    private const val DECLINE_SUMMARY = "롤링 페이퍼 그룹 초대 거절 API"
    private const val DECLINE_DESCRIPTION = "내가 받은 대기 중인 참여 요청을 거절합니다. 거절한 뒤에도 멤버가 다시 초대할 수 있습니다."
    private const val CANCEL_SUMMARY = "롤링 페이퍼 그룹 초대 취소 API"
    private const val CANCEL_DESCRIPTION = "함께 쓰기 멤버가 대기 중인 참여 요청을 취소합니다. 초대를 보낸 멤버와 함께 쓰기를 만든 사람만 취소할 수 있습니다. 취소한 초대는 받은 초대 목록에서 제외되고, 다시 초대할 수 있습니다."
    private val INVITEE_USER_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("inviteeUserSeq").description("초대를 취소할 사용자 식별자")
    private val INVITATION_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("invitationSeq").description("받은 초대 목록의 초대 식별자")
    private val ROLLING_PAPER_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("rollingPaperId").description("롤링 페이퍼 아이디")
    private val CREATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("inviteeUserSeq").description("초대할 친구의 사용자 식별자")
    )

    fun createRollingPaperInvitationCreateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(CREATE_SUMMARY)
                .description(CREATE_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER)
                .requestFields(CREATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperInvitationAcceptHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(ACCEPT_SUMMARY)
                .description(ACCEPT_DESCRIPTION)
                .pathParameters(INVITATION_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperInvitationDeclineHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DECLINE_SUMMARY)
                .description(DECLINE_DESCRIPTION)
                .pathParameters(INVITATION_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperInvitationCancelHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(CANCEL_SUMMARY)
                .description(CANCEL_DESCRIPTION)
                .pathParameters(
                    ROLLING_PAPER_ID_PATH_PARAMETER,
                    INVITEE_USER_SEQ_PATH_PARAMETER
                ),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
