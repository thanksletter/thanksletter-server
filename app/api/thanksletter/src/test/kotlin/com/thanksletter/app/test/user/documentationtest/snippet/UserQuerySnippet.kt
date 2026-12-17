package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object UserQuerySnippet {

    private const val TAG = "사용자"
    private const val PROFILE_SUMMARY = "내 정보 조회 API"
    private const val PROFILE_DESCRIPTION = "로그인한 사용자의 닉네임, 임의 닉네임 여부, 카카오 프로필 사진 주소, 친구 목록 공개 여부, 초대 링크 자동 친구 여부, 휴대폰 번호 인증 여부를 조회합니다."

    fun createUserProfileHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PROFILE_SUMMARY)
                .description(PROFILE_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
