package com.thanksletter.app.test.rollingpaper.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object RollingPaperPostItCommandSnippet {

    private const val TAG = "롤링 페이퍼 포스트잇"
    private const val DELETE_SUMMARY = "포스트잇 삭제 API"
    private const val DELETE_DESCRIPTION = "작성자나 롤링 페이퍼 주인이 포스트잇을 삭제합니다."
    private const val RESTORE_SUMMARY = "포스트잇 복구 API"
    private const val RESTORE_DESCRIPTION = "삭제한 지 10초 안에 포스트잇을 복구합니다."
    private val POST_IT_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("postItId").description("포스트잇 아이디")

    fun createPostItDeleteHandler(identifier: String): RestDocumentationResultHandler {
        val handler = createHandler(
            identifier = identifier,
            summary = DELETE_SUMMARY,
            description = DELETE_DESCRIPTION
        )
        return handler
    }

    fun createPostItRestoreHandler(identifier: String): RestDocumentationResultHandler {
        val handler = createHandler(
            identifier = identifier,
            summary = RESTORE_SUMMARY,
            description = RESTORE_DESCRIPTION
        )
        return handler
    }

    private fun createHandler(
        identifier: String,
        summary: String,
        description: String
    ): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(summary)
                .description(description)
                .pathParameters(POST_IT_ID_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
