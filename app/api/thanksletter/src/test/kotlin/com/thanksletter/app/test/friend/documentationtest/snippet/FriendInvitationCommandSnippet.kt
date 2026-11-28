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

    fun createFriendInvitationIssueHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(ISSUE_SUMMARY)
                .description(ISSUE_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
