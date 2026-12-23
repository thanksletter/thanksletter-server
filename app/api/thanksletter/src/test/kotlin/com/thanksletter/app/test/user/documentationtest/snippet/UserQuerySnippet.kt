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
    private const val STATS_SUMMARY = "내 통계 조회 API"
    private const val UID_SUMMARY = "UID로 사용자 조회 API"
    private const val UID_DESCRIPTION = "UID로 친구로 추가할 사용자의 회원 번호와 닉네임을 조회합니다. UID는 대소문자를 구분하지 않으며, 탈퇴했거나 나를 차단한 사용자는 찾을 수 없습니다."
    private const val STATS_DESCRIPTION = "로그인한 사용자의 받은 쪽지, 보낸 쪽지, 친구, 내 롤링 페이퍼 포스트잇, 내가 만든 롤링 페이퍼 개수를 조회합니다. 각 목록에서 보이지 않는 항목은 개수에서 제외합니다."
    private const val PROFILE_DESCRIPTION = "로그인한 사용자의 UID, 닉네임, 임의 닉네임 여부, 카카오 프로필 사진 주소, 친구 목록 공개 여부, 초대 링크 자동 친구 여부, 현재 약관 동의 여부, 상태 메시지, 롤링 페이퍼 안내 확인 여부, 가입 시각을 조회합니다. statusMessage 는 작성하지 않았으면 null 이고, paperWelcomeSeen 은 빈 롤링 페이퍼 환영 안내, paperCoachSeen 은 포스트잇 붙이기 안내, paperShareSeen 은 공유 권유 안내를 확인했는지 나타내며, joinedAt 은 UTC 기준 시각입니다."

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

    fun createUserStatsHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(STATS_SUMMARY)
                .description(STATS_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createUserByUidHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(UID_SUMMARY)
                .description(UID_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
