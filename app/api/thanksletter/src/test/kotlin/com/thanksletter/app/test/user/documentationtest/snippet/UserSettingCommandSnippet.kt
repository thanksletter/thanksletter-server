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

    private const val NOTIFICATION_SUMMARY = "알림 수신 설정 API"
    private const val NOTIFICATION_DESCRIPTION = "알림 종류마다 알림을 받을지 설정합니다. 가입하면 모두 켜져 있으며, 끄면 이후 해당 종류의 알림을 생성하지 않습니다."
    private val NOTIFICATION_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("type").description("알림 종류 (NOTE_RECEIVED: 새 쪽지, FRIEND_REQUEST_RECEIVED: 친구 요청, POST_IT_RECEIVED: 새 포스트잇)"),
        fieldWithPath("enabled").description("알림 수신 여부 (true: 받음, false: 받지 않음)")
    )

    private const val PAPER_GUIDE_SUMMARY = "롤링 페이퍼 안내 확인 API"
    private const val PAPER_GUIDE_DESCRIPTION = "롤링 페이퍼에 처음 들어왔을 때 보여 주는 안내를 확인했다고 저장합니다. 이미 확인한 안내를 다시 보내도 204를 응답하며, 저장한 확인 여부는 내 정보 조회의 paperWelcomeSeen, paperCoachSeen, paperShareSeen 으로 응답합니다."
    private val PAPER_GUIDE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("guide").description("확인한 안내 종류 (WELCOME: 빈 롤링 페이퍼 환영 안내, COACH: 포스트잇 붙이기 안내, SHARE: 공유 권유 안내)")
    )

    private const val NICKNAME_SUMMARY = "닉네임 변경 API"
    private const val NICKNAME_DESCRIPTION = "로그인한 사용자의 닉네임을 변경합니다. 앞뒤 공백은 제거하고 저장합니다."
    private val NICKNAME_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("nickname").description("변경할 닉네임 (1자 이상 10자 이하)")
    )

    private const val STATUS_MESSAGE_SUMMARY = "상태 메시지 변경 API"
    private const val STATUS_MESSAGE_DESCRIPTION = "로그인한 사용자의 상태 메시지를 변경합니다. 앞뒤 공백은 제거하고 저장하며, 빈 값을 전달하면 상태 메시지를 삭제합니다."
    private val STATUS_MESSAGE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("statusMessage").description("변경할 상태 메시지 (30자 이하, 빈 문자열이면 삭제)")
    )
    private const val PROFILE_IMAGE_UPLOAD_SUMMARY = "프로필 사진 업로드 주소 발급 API"
    private const val PROFILE_IMAGE_UPLOAD_DESCRIPTION = "프로필 사진을 파일 저장소에 직접 올릴 수 있는 업로드 주소를 발급합니다. 발급 한도는 쪽지 사진과 합산해 사용자별 첫 발급부터 1분 동안 최대 30장이며 초과 시 429를 반환합니다. 주소는 5분 동안 유효합니다. 브라우저는 uploadUrl 로 PUT 요청을 보내고, If-None-Match: * 헤더를 반드시 포함합니다. Content-Type 과 파일 크기는 발급할 때 보낸 값과 같아야 합니다. 업로드한 뒤 프로필 사진 변경에 fileId 를 보냅니다."
    private val PROFILE_IMAGE_UPLOAD_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("contentType").description("사진 형식 (image/jpeg, image/png, image/webp)"),
        fieldWithPath("fileSize").description("사진 크기, 바이트 (1~10,485,760)")
    )

    private const val PROFILE_IMAGE_UPDATE_SUMMARY = "프로필 사진 변경 API"
    private const val PROFILE_IMAGE_UPDATE_DESCRIPTION = "업로드를 마친 사진을 프로필 사진으로 등록합니다. 이미 등록한 사진이 있으면 새 사진으로 교체하고 이전 사진은 삭제합니다."
    private val PROFILE_IMAGE_UPDATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("fileId").description("업로드 주소를 발급할 때 받은 파일 ID")
    )

    private const val PROFILE_IMAGE_DELETE_SUMMARY = "프로필 사진 삭제 API"
    private const val PROFILE_IMAGE_DELETE_DESCRIPTION = "직접 등록한 프로필 사진을 삭제합니다. 삭제하면 내 정보 조회에서 카카오 프로필 사진을 응답합니다. 등록한 사진이 없어도 성공으로 응답합니다."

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

    fun createNotificationUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(NOTIFICATION_SUMMARY)
                .description(NOTIFICATION_DESCRIPTION)
                .requestFields(NOTIFICATION_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createPaperGuideUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PAPER_GUIDE_SUMMARY)
                .description(PAPER_GUIDE_DESCRIPTION)
                .requestFields(PAPER_GUIDE_REQUEST_FIELDS),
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

    fun createStatusMessageUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(STATUS_MESSAGE_SUMMARY)
                .description(STATUS_MESSAGE_DESCRIPTION)
                .requestFields(STATUS_MESSAGE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createProfileImageUploadHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PROFILE_IMAGE_UPLOAD_SUMMARY)
                .description(PROFILE_IMAGE_UPLOAD_DESCRIPTION)
                .requestFields(PROFILE_IMAGE_UPLOAD_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createProfileImageUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PROFILE_IMAGE_UPDATE_SUMMARY)
                .description(PROFILE_IMAGE_UPDATE_DESCRIPTION)
                .requestFields(PROFILE_IMAGE_UPDATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createProfileImageDeleteHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PROFILE_IMAGE_DELETE_SUMMARY)
                .description(PROFILE_IMAGE_DELETE_DESCRIPTION),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
