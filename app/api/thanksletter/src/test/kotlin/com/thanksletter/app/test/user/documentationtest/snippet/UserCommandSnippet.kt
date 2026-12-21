package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath

object UserCommandSnippet {

    private const val TAG = "사용자"
    private const val TERMS_AGREEMENT_SUMMARY = "약관 동의 API"
    private const val TERMS_AGREEMENT_DESCRIPTION = "로그인한 사용자의 서비스 이용약관과 개인정보 수집·이용 동의를 현재 버전으로 저장하고, 나에게 받기 롤링 페이퍼를 생성합니다. 두 약관을 모두 보내야 하며, 이미 현재 버전에 동의한 약관은 다시 저장하지 않습니다."
    private val TERMS_AGREEMENT_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("termsCodes").description("동의한 약관 코드 목록 (SERVICE: 서비스 이용약관, PRIVACY: 개인정보 수집·이용 동의)")
    )
    private const val SIGN_UP_CANCEL_SUMMARY = "가입 취소 API"
    private const val SIGN_UP_CANCEL_DESCRIPTION = "약관에 동의하지 않은 사용자의 가입을 취소합니다. 사용자와 카카오 계정 연결을 삭제하고 모든 기기의 로그인 세션을 삭제한 뒤 액세스 토큰 쿠키와 리프레시 토큰 쿠키를 만료합니다. 이미 약관에 동의한 사용자는 가입을 취소할 수 없습니다."
    private const val WITHDRAWAL_SUMMARY = "회원 탈퇴 API"
    private const val WITHDRAWAL_DESCRIPTION = "로그인한 사용자를 탈퇴 처리합니다. 회원 정보는 삭제하지 않고 사용자와 카카오 계정 연결에 탈퇴 표시만 남기며, 모든 기기의 로그인 세션을 삭제한 뒤 액세스 토큰 쿠키와 리프레시 토큰 쿠키를 만료합니다. 같은 카카오 계정으로 다시 로그인하면 새 사용자로 가입합니다."

    fun createTermsAgreementHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(TERMS_AGREEMENT_SUMMARY)
                .description(TERMS_AGREEMENT_DESCRIPTION)
                .requestFields(TERMS_AGREEMENT_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createSignUpCancelHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SIGN_UP_CANCEL_SUMMARY)
                .description(SIGN_UP_CANCEL_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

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
