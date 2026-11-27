package com.thanksletter.admin.core.user.application.command

import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity

data class SocialProfileUpdateCommand(
    val socialAccount: SocialAccount,
    val socialProfile: SocialProfile
) {

    fun providerCode(): String {
        return socialAccount.providerCode()
    }

    fun providerSubject(): String {
        return socialAccount.subject
    }

    fun updateProfileOf(userSocialAccount: UserSocialAccountJpaEntity) {
        userSocialAccount.updateProfile(
            nickname = socialProfile.nickname,
            profileImageUrl = socialProfile.profileImageUrl,
            email = socialProfile.email,
            gender = socialProfile.gender,
            ageRange = socialProfile.ageRange,
            birthday = socialProfile.birthday,
            birthdayType = socialProfile.birthdayType
        )
    }
}
