package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.HeaderDescriptorWithType
import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceDocumentation.headerWithName
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object LoginCallbackCommandSnippet {

    private const val TAG = "로그인"
    private const val LOGIN_SUMMARY = "카카오 로그인 API"
    private const val LOGIN_DESCRIPTION = "카카오 로그인을 마친 브라우저가 이동하는 주소입니다. 로그인에 성공하면 액세스 토큰과 리프레시 토큰을 쿠키에 저장하고 첫 화면으로 이동합니다. 로그인을 취소하면 오류 코드 없이 첫 화면으로 이동합니다. 카카오 닉네임을 제공받지 못하면 닉네임 추가 동의 화면으로 이동합니다. 로그인에 실패하면 오류 코드를 담아 첫 화면으로 이동합니다."
    private val LOGIN_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("code").description("카카오가 전달한 인가 코드").optional(),
        parameterWithName("state").description("로그인 주소를 발급할 때 받은 상태 값").optional(),
        parameterWithName("error").description("카카오가 전달한 로그인 실패 코드").optional(),
        parameterWithName("error_description").description("카카오가 전달한 로그인 실패 사유").optional()
    )
    private val LOGIN_SUCCESS_RESPONSE_HEADERS: List<HeaderDescriptorWithType> = listOf(
        headerWithName("Location").description("로그인 후 이동할 주소"),
        headerWithName("Set-Cookie").description("액세스 토큰 쿠키(TL_AT), 리프레시 토큰 쿠키(TL_RT), 만료된 로그인 상태 값 쿠키")
    )
    private val LOGIN_CANCEL_RESPONSE_HEADERS: List<HeaderDescriptorWithType> = listOf(
        headerWithName("Location").description("첫 화면 주소"),
        headerWithName("Set-Cookie").description("만료된 로그인 상태 값 쿠키")
    )
    private val NICKNAME_CONSENT_RESPONSE_HEADERS: List<HeaderDescriptorWithType> = listOf(
        headerWithName("Location").description("카카오 닉네임 추가 동의 화면 주소"),
        headerWithName("Set-Cookie").description("닉네임 추가 동의용 로그인 상태 값 쿠키")
    )
    private val LOGIN_FAILURE_RESPONSE_HEADERS: List<HeaderDescriptorWithType> = listOf(
        headerWithName("Location").description("오류 코드(loginError)를 담은 이동 주소")
    )

    fun createLoginSuccessHandler(identifier: String): RestDocumentationResultHandler {
        return createLoginHandler(
            identifier = identifier,
            responseHeaders = LOGIN_SUCCESS_RESPONSE_HEADERS
        )
    }

    fun createLoginCancelHandler(identifier: String): RestDocumentationResultHandler {
        return createLoginHandler(
            identifier = identifier,
            responseHeaders = LOGIN_CANCEL_RESPONSE_HEADERS
        )
    }

    fun createNicknameConsentHandler(identifier: String): RestDocumentationResultHandler {
        return createLoginHandler(
            identifier = identifier,
            responseHeaders = NICKNAME_CONSENT_RESPONSE_HEADERS
        )
    }

    fun createLoginFailureHandler(identifier: String): RestDocumentationResultHandler {
        return createLoginHandler(
            identifier = identifier,
            responseHeaders = LOGIN_FAILURE_RESPONSE_HEADERS
        )
    }

    private fun createLoginHandler(
        identifier: String,
        responseHeaders: List<HeaderDescriptorWithType>
    ): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(LOGIN_SUMMARY)
                .description(LOGIN_DESCRIPTION)
                .queryParameters(*LOGIN_QUERY_PARAMETERS.toTypedArray())
                .responseHeaders(*responseHeaders.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
