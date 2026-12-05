package com.thanksletter.app.core.user.application.dto

import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity

data class UserProfileDto(
    val userSeq: Long,
    val nickname: String,
    val profileImageUrl: String?,
    val friendListPublic: Boolean,
    val invitationAutoFriend: Boolean,
    val phoneVerified: Boolean
) {

    companion object {
        fun of(
            user: UserJpaEntity,
            userSocialAccount: UserSocialAccountJpaEntity?
        ): UserProfileDto {
            return UserProfileDto(
                userSeq = user.seq!!,
                nickname = user.nickname,
                profileImageUrl = userSocialAccount?.profileImageUrl,
                friendListPublic = user.friendListPublic,
                invitationAutoFriend = user.invitationAutoFriend,
                phoneVerified = user.phoneVerified
            )
        }
    }
}
