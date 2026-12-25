package com.thanksletter.app.core.user.presentation.response

import com.thanksletter.app.core.user.application.dto.query.UserProfileDto
import java.time.Instant
import java.time.ZoneOffset.UTC

class UserProfileResponse(
    val userSeq: Long,
    val uid: String,
    val nickname: String,
    val randomNickname: Boolean,
    val profileImageUrl: String?,
    val profileImageFileId: String?,
    val friendListPublic: Boolean,
    val invitationAutoFriend: Boolean,
    val noteNotification: Boolean,
    val friendRequestNotification: Boolean,
    val postItNotification: Boolean,
    val termsAgreed: Boolean,
    val statusMessage: String?,
    val paperWelcomeSeen: Boolean,
    val paperCoachSeen: Boolean,
    val paperShareSeen: Boolean,
    val joinedAt: Instant
) {

    companion object {
        fun from(userProfile: UserProfileDto): UserProfileResponse {
            return UserProfileResponse(
                userSeq = userProfile.userSeq,
                uid = userProfile.uid,
                nickname = userProfile.nickname,
                randomNickname = userProfile.randomNickname,
                profileImageUrl = userProfile.profileImageUrl,
                profileImageFileId = userProfile.profileImageFileId,
                friendListPublic = userProfile.friendListPublic,
                invitationAutoFriend = userProfile.invitationAutoFriend,
                noteNotification = userProfile.noteNotification,
                friendRequestNotification = userProfile.friendRequestNotification,
                postItNotification = userProfile.postItNotification,
                termsAgreed = userProfile.termsAgreed,
                statusMessage = userProfile.statusMessage,
                paperWelcomeSeen = userProfile.paperWelcomeSeen,
                paperCoachSeen = userProfile.paperCoachSeen,
                paperShareSeen = userProfile.paperShareSeen,
                joinedAt = userProfile.joinedAt.toInstant(UTC)
            )
        }
    }
}
