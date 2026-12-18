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
    private const val FRIEND_LIST_VISIBILITY_DESCRIPTION = "다른 사용자에게 내 친구 목록을 공개할지 설정합니다. 가입하면 공개 상태입니다."
    private val FRIEND_LIST_VISIBILITY_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("friendListPublic").description("친구 목록 공개 여부 (true: 공개, false: 비공개)")
    )

    private const val INVITATION_AUTO_FRIEND_SUMMARY = "초대 링크 자동 친구 설정 API"
    private const val INVITATION_AUTO_FRIEND_DESCRIPTION = "내 친구 초대 링크로 들어온 사람을 요청 수락 없이 바로 친구로 등록할지 설정합니다. 가입하면 켜져 있습니다."
    private val INVITATION_AUTO_FRIEND_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("invitationAutoFriend").description("초대 링크 자동 친구 여부 (true: 바로 친구 등록, false: 친구 요청으로 처리)")
    )

    private const val NICKNAME_SUMMARY = "닉네임 변경 API"
    private const val NICKNAME_DESCRIPTION = "로그인한 사용자의 닉네임을 변경합니다. 앞뒤 공백은 제거하고 저장합니다."
    private val NICKNAME_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("nickname").description("변경할 닉네임 (1자 이상 10자 이하)")
    )

    fun createFriendListVisibilityUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(FRIEND_LIST_VISIBILITY_SUMMARY)
                .description(FRIEND_LIST_VISIBILITY_DESCRIPTION)
                .requestFields(FRIEND_LIST_VISIBILITY_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createInvitationAutoFriendUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(INVITATION_AUTO_FRIEND_SUMMARY)
                .description(INVITATION_AUTO_FRIEND_DESCRIPTION)
                .requestFields(INVITATION_AUTO_FRIEND_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createNicknameUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(NICKNAME_SUMMARY)
                .description(NICKNAME_DESCRIPTION)
                .requestFields(NICKNAME_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
