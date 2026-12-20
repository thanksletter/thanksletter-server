package com.thanksletter.app.test.notification.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint

object NotificationCommandSnippet {

    private const val TAG = "알림"
    private const val READ_SUMMARY = "알림 읽음 처리 API"
    private const val READ_DESCRIPTION = "내 알림 하나를 읽음으로 처리합니다. 이미 읽은 알림은 처음 읽은 시각을 유지합니다."
    private const val READ_ALL_SUMMARY = "알림 모두 읽음 처리 API"
    private const val READ_ALL_DESCRIPTION = "내가 받은 알림 중 읽지 않은 알림을 모두 읽음으로 처리합니다."

    fun createReadHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(READ_SUMMARY)
                .description(READ_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createReadAllHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(READ_ALL_SUMMARY)
                .description(READ_ALL_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
