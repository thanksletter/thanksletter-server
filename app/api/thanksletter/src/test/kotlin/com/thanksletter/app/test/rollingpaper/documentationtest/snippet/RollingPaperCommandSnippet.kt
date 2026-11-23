package com.thanksletter.app.test.rollingpaper.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath

object RollingPaperCommandSnippet {

    private const val TAG = "롤링 페이퍼"
    private const val CREATE_SUMMARY = "롤링 페이퍼 생성 API"
    private const val CREATE_DESCRIPTION = "로그인한 사용자가 롤링 페이퍼를 생성합니다. 내 롤링 페이퍼는 사용자마다 1장만 생성할 수 있습니다."
    private val CREATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("paperType").description("종류 (PERSONAL: 나에게 받기, GROUP: 함께 쓰기)"),
        fieldWithPath("title").description("제목 (최대 20자)"),
        fieldWithPath("description").description("설명 (최대 40자)").optional(),
        fieldWithPath("backgroundColor").description("배경 색"),
        fieldWithPath("backgroundPattern").description("배경 무늬"),
        fieldWithPath("password").description("함께 쓰기 비밀번호 (숫자 4자리)").optional()
    )

    fun createRollingPaperCreateHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(CREATE_SUMMARY)
                .description(CREATE_DESCRIPTION)
                .requestFields(CREATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
