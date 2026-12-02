package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object LoginCommandSnippet {

    private const val TAG = "로그인"
    private const val AUTHORIZATION_URL_SUMMARY = "카카오 로그인 주소 발급 API"
    private const val AUTHORIZATION_URL_DESCRIPTION = "카카오 로그인 주소를 발급합니다. 주소에 담긴 상태 값은 로그인 상태 값 쿠키에도 저장되며 5분 동안 유효합니다."
    private const val LOGIN_SUMMARY = "카카오 로그인 API"
    private const val LOGIN_DESCRIPTION = "카카오 로그인을 마친 뒤 돌아온 인가 코드와 상태 값으로 로그인합니다. 처음 로그인한 카카오 계정은 자동으로 가입되며, 로그인 주소를 발급한 브라우저에서만 로그인할 수 있습니다."
    private val LOGIN_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("code").description("카카오가 전달한 인가 코드"),
        parameterWithName("state").description("로그인 주소를 발급할 때 받은 상태 값")
    )

    fun createAuthorizationUrlHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(AUTHORIZATION_URL_SUMMARY)
                .description(AUTHORIZATION_URL_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createLoginHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(LOGIN_SUMMARY)
                .description(LOGIN_DESCRIPTION)
                .queryParameters(*LOGIN_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
