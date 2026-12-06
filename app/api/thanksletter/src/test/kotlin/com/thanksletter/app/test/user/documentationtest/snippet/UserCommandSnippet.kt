package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object UserCommandSnippet {

    private const val TAG = "사용자"
    private const val WITHDRAWAL_SUMMARY = "회원 탈퇴 API"
    private const val WITHDRAWAL_DESCRIPTION = "로그인한 사용자를 탈퇴 처리합니다. 닉네임과 휴대폰 번호, 카카오 계정 연결을 삭제하고 모든 기기의 로그인 세션을 삭제한 뒤 액세스 토큰 쿠키와 리프레시 토큰 쿠키를 만료합니다. 같은 카카오 계정으로 다시 로그인하면 새 사용자로 가입합니다."

    fun createWithdrawalHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(WITHDRAWAL_SUMMARY)
                .description(WITHDRAWAL_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
