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

object RollingPaperAnonymousParticipantCommandSnippet {

    private const val TAG = "롤링 페이퍼 비회원 참여"
    private const val JOIN_SUMMARY = "롤링 페이퍼 비회원 참여 API"
    private const val JOIN_DESCRIPTION = "로그인하지 않은 사용자가 롤링 페이퍼에 익명으로 참여하고 익명 세션 쿠키(anonymous_key)를 받습니다. 나에게 받기는 비밀번호 없이, 함께 쓰기는 비밀번호로 참여하며, 이미 참여한 쿠키는 비밀번호를 다시 확인하지 않습니다."
    private val ROLLING_PAPER_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("rollingPaperId").description("롤링 페이퍼 아이디")
    private val JOIN_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("password").description("함께 쓰기 비밀번호 (숫자 4자리, 나에게 받기는 생략)").optional()
    )

    fun createAnonymousJoinHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(JOIN_SUMMARY)
                .description(JOIN_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER)
                .requestFields(JOIN_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
