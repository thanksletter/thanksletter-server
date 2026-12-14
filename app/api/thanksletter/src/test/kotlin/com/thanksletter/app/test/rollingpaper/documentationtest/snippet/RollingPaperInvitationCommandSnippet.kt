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
    private const val CREATE_DESCRIPTION = "함께 쓰기 멤버가 친구에게 참여 요청을 보냅니다. 초대받은 친구가 승인해야 멤버로 참여합니다. 내가 차단한 친구는 초대할 수 없습니다. 거절하거나 취소된 친구와 나간 멤버는 다시 초대할 수 있습니다."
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
}
