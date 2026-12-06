package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object TokenCommandSnippet {

    private const val TAG = "로그인"
    private const val REISSUE_SUMMARY = "로그인 토큰 재발급 API"
    private const val REISSUE_DESCRIPTION = "리프레시 토큰 쿠키로 액세스 토큰과 리프레시 토큰을 새로 발급합니다. 직전 리프레시 토큰으로 10초 안에 다시 요청하면 현재 리프레시 토큰을 응답하고, 그 밖에 이미 사용한 리프레시 토큰이면 로그인 세션을 삭제합니다. 재발급하지 못하면 401로 응답하고 액세스 토큰 쿠키와 리프레시 토큰 쿠키를 만료합니다."

    fun createReissueHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(REISSUE_SUMMARY)
                .description(REISSUE_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
