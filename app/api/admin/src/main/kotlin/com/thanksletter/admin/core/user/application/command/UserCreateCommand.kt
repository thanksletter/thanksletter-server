package com.thanksletter.admin.core.user.application.command

import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity

data class UserCreateCommand(
    val socialAccount: SocialAccount,
    val socialProfile: SocialProfile
) {

    fun toUserEntity(nickname: String): UserJpaEntity {
        return UserJpaEntity(_nickname = nickname)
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
