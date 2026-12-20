package com.thanksletter.app.test.notification.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object NotificationQuerySnippet {

    private const val TAG = "알림"
    private const val LIST_SUMMARY = "알림 목록 조회 API"
    private const val LIST_DESCRIPTION = "로그인한 사용자가 받은 알림을 최신순으로 조회합니다. 다음 페이지는 마지막 알림 번호를 index로 보내 조회하고, limit은 1개에서 50개까지 지정할 수 있습니다. 새 알림은 /api/notifications/connections 웹소켓으로 NOTIFICATION_CREATED 메시지를 받습니다."
    private const val UNREAD_COUNT_SUMMARY = "안 읽은 알림 개수 조회 API"
    private const val UNREAD_COUNT_DESCRIPTION = "로그인한 사용자가 아직 읽지 않은 알림 개수를 조회합니다."

    fun createNotificationsHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(LIST_SUMMARY)
                .description(LIST_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createUnreadCountHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(UNREAD_COUNT_SUMMARY)
                .description(UNREAD_COUNT_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
