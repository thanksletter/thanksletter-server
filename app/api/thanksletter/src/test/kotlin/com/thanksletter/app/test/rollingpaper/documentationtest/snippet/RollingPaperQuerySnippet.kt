package com.thanksletter.app.test.rollingpaper.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object RollingPaperQuerySnippet {

    private const val TAG = "롤링 페이퍼"
    private const val DETAIL_SUMMARY = "롤링 페이퍼 조회 API"
    private const val DETAIL_DESCRIPTION = "주인과 함께 쓰기 멤버가 롤링 페이퍼 정보와 삭제되거나 숨김 처리되지 않은 포스트잇을 조회합니다. 공유 링크 토큰은 주인에게만 응답합니다."
    private const val SHARED_DETAIL_SUMMARY = "공유 링크 롤링 페이퍼 조회 API"
    private const val SHARED_DETAIL_DESCRIPTION = "공유 링크로 들어온 사용자가 롤링 페이퍼를 조회합니다. 공유 링크를 공개 중지한 나에게 받기는 주인만 조회할 수 있고, 함께 쓰기는 멤버만 조회할 수 있습니다. 재발급 전의 공유 링크로는 조회할 수 없습니다."
    private val SHARE_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("shareToken").description("공유 링크 토큰")
    private val ROLLING_PAPER_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("rollingPaperId").description("롤링 페이퍼 아이디")

    fun createRollingPaperDetailHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DETAIL_SUMMARY)
                .description(DETAIL_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }

    fun createSharedRollingPaperDetailHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SHARED_DETAIL_SUMMARY)
                .description(SHARED_DETAIL_DESCRIPTION)
                .pathParameters(SHARE_TOKEN_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
