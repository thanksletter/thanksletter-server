package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object LoginCommandSnippet {

    private const val TAG = "로그인"
    private const val AUTHORIZATION_URL_SUMMARY = "카카오 로그인 주소 발급 API"
    private const val AUTHORIZATION_URL_DESCRIPTION = "카카오 로그인 주소를 발급합니다. 주소에 담긴 상태 값은 로그인 상태 값 쿠키에도 저장되며 5분 동안 유효합니다."
    private const val GOOGLE_AUTHORIZATION_URL_SUMMARY = "구글 로그인 주소 발급 API"
    private const val GOOGLE_AUTHORIZATION_URL_DESCRIPTION = "구글 로그인 주소를 발급합니다. 주소에 담긴 상태 값은 로그인 상태 값 쿠키에도 저장되며 5분 동안 유효합니다."
    private const val LOGOUT_SUMMARY = "로그아웃 API"
    private const val LOGOUT_DESCRIPTION = "리프레시 토큰 쿠키로 로그인 세션을 찾아 삭제하고 액세스 토큰 쿠키와 리프레시 토큰 쿠키를 만료합니다. 액세스 토큰이 만료됐거나 토큰 쿠키가 없어도 204로 응답합니다."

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

    fun createGoogleAuthorizationUrlHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(GOOGLE_AUTHORIZATION_URL_SUMMARY)
                .description(GOOGLE_AUTHORIZATION_URL_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createLogoutHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(LOGOUT_SUMMARY)
                .description(LOGOUT_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
