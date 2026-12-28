package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.image.presentation.PhotoFileIdsValidator
import com.thanksletter.app.core.user.application.dto.command.LoginCommand
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUploadCommand
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserNicknameUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserNotificationUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserPaperGuideUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserStatusMessageUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.UNDER_14_USER
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.ACCESS_DENIED_ERROR
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.KAKAO_UNDER_14_ERROR_DESCRIPTION
import com.thanksletter.app.core.user.presentation.request.ProfileImageUpdateRequest
import com.thanksletter.app.core.user.presentation.request.ProfileImageUploadRequest
import com.thanksletter.app.core.user.presentation.request.UserBlockCreateRequest
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNicknameUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNotificationUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserPaperGuideUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserStatusMessageUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserTermsAgreementCreateRequest
import com.thanksletter.domain.image.ImageFilePolicy
import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.domain.user.PaperGuide
import com.thanksletter.domain.user.TermsCode
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.social.SocialProvider
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity.Companion.NICKNAME_MAX_LENGTH
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity.Companion.STATUS_MESSAGE_MAX_LENGTH
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class UserClientValidator {

    fun validateLoginCallbackRequest(
        provider: SocialProvider,
        code: String?,
        state: String?,
        stateCookie: String?,
        error: String?,
        errorDescription: String?,
        requestedAt: Instant
    ): LoginCommand {
        if (error == ACCESS_DENIED_ERROR && errorDescription == KAKAO_UNDER_14_ERROR_DESCRIPTION) {
            throw UserTypeException.from(codeAndMessage = UNDER_14_USER)
        }
        if (code.isNullOrBlank() || state.isNullOrBlank()) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "로그인 요청 값이 비어 있습니다."
            )
        }
        return LoginCommand(
            provider = provider,
            code = code,
            state = state,
            stateCookie = stateCookie,
            requestedAt = requestedAt
        )
    }

    fun validateUserBlockCreateRequest(
        request: UserBlockCreateRequest
    ): UserBlockCreateCommand {
        val blockedUserSeq = request.blockedUserSeq
        if (blockedUserSeq == null || blockedUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "차단할 사용자가 올바르지 않습니다."
            )
        }
        return UserBlockCreateCommand(
            blockedUserSeq = blockedUserSeq
        )
    }

    fun validateBlockedUserSeq(blockedUserSeq: Long) {
        if (blockedUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "차단을 해제할 사용자가 올바르지 않습니다."
            )
        }
    }

    fun validateUserFriendListVisibilityUpdateRequest(request: UserFriendListVisibilityUpdateRequest): UserFriendListVisibilityUpdateCommand {
        val friendListPublic = request.friendListPublic
        if (friendListPublic == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 목록 공개 여부를 입력해주세요."
            )
        }
        return UserFriendListVisibilityUpdateCommand(friendListPublic = friendListPublic)
    }

    fun validateUserInvitationAutoFriendUpdateRequest(request: UserInvitationAutoFriendUpdateRequest): UserInvitationAutoFriendUpdateCommand {
        val invitationAutoFriend = request.invitationAutoFriend
        if (invitationAutoFriend == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "초대 링크 자동 친구 여부를 입력해주세요."
            )
        }
        return UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = invitationAutoFriend)
    }

    fun validateUserNotificationUpdateRequest(request: UserNotificationUpdateRequest): UserNotificationUpdateCommand {
        val type = NotificationType.findConfigurableByName(name = request.type)
            ?: throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "설정할 알림 종류가 올바르지 않습니다."
            )
        val enabled = request.enabled
            ?: throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "알림 수신 여부를 입력해주세요."
            )
        return UserNotificationUpdateCommand(
            type = type,
            enabled = enabled
        )
    }

    fun validateUserPaperGuideUpdateRequest(request: UserPaperGuideUpdateRequest): UserPaperGuideUpdateCommand {
        val guide = PaperGuide.findByName(name = request.guide)
            ?: throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "확인한 안내 종류가 올바르지 않습니다."
            )
        return UserPaperGuideUpdateCommand(guide = guide)
    }

    fun validateUserNicknameUpdateRequest(request: UserNicknameUpdateRequest): UserNicknameUpdateCommand {
        val nickname = request.nickname?.trim()
        if (nickname.isNullOrEmpty() || NICKNAME_MAX_LENGTH < nickname.codePointCount(0, nickname.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "닉네임은 1자 이상 ${NICKNAME_MAX_LENGTH}자 이하로 입력해주세요."
            )
        }
        return UserNicknameUpdateCommand(nickname = nickname)
    }

    fun validateUserStatusMessageUpdateRequest(request: UserStatusMessageUpdateRequest): UserStatusMessageUpdateCommand {
        val statusMessage = request.statusMessage?.trim()
        if (statusMessage == null || STATUS_MESSAGE_MAX_LENGTH < statusMessage.codePointCount(0, statusMessage.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "상태 메시지는 ${STATUS_MESSAGE_MAX_LENGTH}자 이하로 입력해주세요."
            )
        }
        return UserStatusMessageUpdateCommand(statusMessage = statusMessage.ifEmpty { null })
    }

    fun validateProfileImageUploadRequest(request: ProfileImageUploadRequest): ProfileImageUploadCommand {
        val contentType = request.contentType
        if (contentType == null || !ImageFilePolicy.isAllowedContentType(contentType = contentType)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "JPEG, PNG, WebP 사진만 올릴 수 있습니다."
            )
        }
        val fileSize = request.fileSize
        if (fileSize == null || !ImageFilePolicy.isAllowedFileSize(fileSize = fileSize)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "프로필 사진은 10MB까지 올릴 수 있습니다."
            )
        }
        return ProfileImageUploadCommand(
            contentType = contentType,
            fileSize = fileSize
        )
    }

    fun validateProfileImageUpdateRequest(request: ProfileImageUpdateRequest): ProfileImageUpdateCommand {
        val fileId = PhotoFileIdsValidator.validateFileIds(fileIds = listOfNotNull(request.fileId))
            .firstOrNull()
            ?: throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "프로필 사진 파일 ID를 입력해주세요."
            )
        return ProfileImageUpdateCommand(fileId = fileId)
    }

    fun validateUserTermsAgreementCreateRequest(request: UserTermsAgreementCreateRequest): UserTermsAgreementCreateCommand {
        val termsCodes = request.termsCodes.orEmpty()
            .mapNotNull { termsCode -> TermsCode.findByName(name = termsCode) }
            .toSet()
        if (termsCodes.size != request.termsCodes.orEmpty().size || !TermsCode.isAllIncluded(termsCodes = termsCodes)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "필수 약관에 모두 동의해주세요."
            )
        }
        return UserTermsAgreementCreateCommand(termsCodes = termsCodes)
    }
}
