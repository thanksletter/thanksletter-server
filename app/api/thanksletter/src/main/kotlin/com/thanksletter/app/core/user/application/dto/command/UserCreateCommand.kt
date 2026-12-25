package com.thanksletter.app.core.user.application.dto.command

import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity
import java.time.Instant

data class UserCreateCommand(
    private val socialAccount: SocialAccount,
    private val socialProfile: SocialProfile,
    val createdAt: Instant
) {

    fun providerCode(): String {
        return socialAccount.providerCode()
    }

    fun providerSubject(): String {
        return socialAccount.subject
    }

    fun nickname(): String? {
        return socialProfile.nickname
    }

    fun toUserEntity(
        uid: String,
        nickname: String
    ): UserJpaEntity {
        return UserJpaEntity(
            uid = uid,
            _nickname = nickname
        )
    }

    fun toUserSocialAccountEntity(userSeq: Long): UserSocialAccountJpaEntity {
        return UserSocialAccountJpaEntity(
            userSeq = userSeq,
            provider = socialAccount.providerCode(),
            providerSubject = socialAccount.subject,
            profileImageUrl = socialProfile.profileImageUrl,
            email = socialProfile.email,
            gender = socialProfile.gender,
            ageRange = socialProfile.ageRange,
            birthday = socialProfile.birthday,
            birthdayType = socialProfile.birthdayType
        )
    }
}
