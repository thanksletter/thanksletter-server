package com.thanksletter.app.test.user.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath

object UserSettingCommandSnippet {

    private const val TAG = "사용자 설정"
    private const val FRIEND_LIST_VISIBILITY_SUMMARY = "친구 목록 공개 설정 API"
    private const val FRIEND_LIST_VISIBILITY_DESCRIPTION = "다른 사용자에게 내 친구 목록을 공개할지 설정합니다. 가입하면 비공개 상태입니다."
    private val FRIEND_LIST_VISIBILITY_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("friendListPublic").description("친구 목록 공개 여부 (true: 공개, false: 비공개)")
    )

    fun createFriendListVisibilityUpdateHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(FRIEND_LIST_VISIBILITY_SUMMARY)
                .description(FRIEND_LIST_VISIBILITY_DESCRIPTION)
                .requestFields(FRIEND_LIST_VISIBILITY_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
