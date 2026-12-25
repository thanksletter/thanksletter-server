package com.thanksletter.app.core.user.application.dto.query

import com.thanksletter.app.core.user.application.RandomNicknameGenerator
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity
import java.time.LocalDateTime

data class UserProfileDto(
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
    val joinedAt: LocalDateTime
) {

    companion object {
        fun of(
            user: UserJpaEntity,
            userSocialAccount: UserSocialAccountJpaEntity?,
            termsAgreed: Boolean
        ): UserProfileDto {
            return UserProfileDto(
                userSeq = user.seq!!,
                uid = user.uid,
                nickname = user.nickname,
                randomNickname = RandomNicknameGenerator.isRandomNickname(nickname = user.nickname),
                profileImageUrl = userSocialAccount?.profileImageUrl,
                profileImageFileId = null,
                friendListPublic = user.friendListPublic,
                invitationAutoFriend = user.invitationAutoFriend,
                noteNotification = user.noteNotification,
                friendRequestNotification = user.friendRequestNotification,
                postItNotification = user.postItNotification,
                termsAgreed = termsAgreed,
                statusMessage = user.statusMessage,
                paperWelcomeSeen = user.paperWelcomeSeen,
                paperCoachSeen = user.paperCoachSeen,
                paperShareSeen = user.paperShareSeen,
                joinedAt = user.createdAt!!
            )
        }
    }
}
