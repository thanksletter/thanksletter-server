package com.thanksletter.app.core.user.presentation.response

import com.thanksletter.app.core.user.application.dto.UserProfileDto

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
    val phoneVerified: Boolean,
    val termsAgreed: Boolean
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
                phoneVerified = userProfile.phoneVerified,
                termsAgreed = userProfile.termsAgreed
            )
        }
    }
}
