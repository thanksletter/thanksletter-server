package com.thanksletter.app.test.friend.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object FriendInvitationQuerySnippet {

    private const val TAG = "친구"
    private const val INVITER_SUMMARY = "친구 초대 링크 조회 API"
    private const val INVITER_DESCRIPTION = "친구 초대 링크를 보낸 사람의 식별자와 닉네임, 내 초대 링크 여부, 이미 친구인지 여부를 조회합니다. 초대한 사람이 탈퇴했거나 나를 차단했으면 404 응답을 받습니다."

    private const val PREVIEW_SUMMARY = "친구 초대 링크 미리보기 API"
    private const val PREVIEW_DESCRIPTION = "로그인 없이 친구 초대 링크 토큰으로 초대한 사람의 닉네임과 프로필 사진 주소를 조회합니다. 카카오톡 공유 미리보기에 사용합니다. 프로필 사진은 직접 등록한 사진이 있으면 일정 시간 동안만 유효한 열람 주소를, 없으면 카카오 프로필 사진 주소를 응답합니다. 초대한 사람이 탈퇴했으면 inviterNickname 과 inviterProfileImageUrl 은 null 입니다. 없는 초대 링크는 404를 응답합니다."

    fun createFriendInvitationInviterHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(INVITER_SUMMARY)
                .description(INVITER_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createFriendInvitationPreviewHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PREVIEW_SUMMARY)
                .description(PREVIEW_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
