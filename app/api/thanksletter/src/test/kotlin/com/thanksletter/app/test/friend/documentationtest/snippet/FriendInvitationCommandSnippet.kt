package com.thanksletter.app.test.friend.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object FriendInvitationCommandSnippet {

    private const val TAG = "친구"
    private const val ISSUE_SUMMARY = "친구 초대 링크 발급 API"
    private const val ISSUE_DESCRIPTION = "친구를 초대할 링크의 토큰과 ShortURL을 발급합니다. 이미 발급한 링크가 있으면 같은 토큰과 ShortURL을 응답합니다."

    private const val ACCEPT_SUMMARY = "친구 초대 링크 수락 API"
    private const val ACCEPT_DESCRIPTION = "친구 초대 링크를 수락합니다. 초대한 사람의 초대 링크 자동 친구 설정이 켜져 있으면 바로 친구가 되어 FRIEND를, 꺼져 있으면 친구 요청을 보내 REQUESTED를 응답합니다."

    fun createFriendInvitationIssueHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(ISSUE_SUMMARY)
                .description(ISSUE_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createFriendInvitationAcceptHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(ACCEPT_SUMMARY)
                .description(ACCEPT_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
