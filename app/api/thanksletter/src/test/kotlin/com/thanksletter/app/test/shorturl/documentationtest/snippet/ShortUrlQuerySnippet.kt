package com.thanksletter.app.test.shorturl.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object ShortUrlQuerySnippet {

    private const val TAG = "ShortURL"
    private const val REDIRECT_SUMMARY = "ShortURL 이동 API"
    private const val REDIRECT_DESCRIPTION = "ShortURL 코드에 해당하는 화면 주소로 302 이동합니다. 응답은 캐시하지 않습니다."
    private val CODE_PATH_PARAMETER: ParameterDescriptor = parameterWithName("code").description("ShortURL 코드 (영문 대소문자, 숫자 8자)")

    fun createShortUrlRedirectHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(REDIRECT_SUMMARY)
                .description(REDIRECT_DESCRIPTION)
                .pathParameters(CODE_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
