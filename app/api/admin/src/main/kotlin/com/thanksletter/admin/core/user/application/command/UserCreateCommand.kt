package com.thanksletter.admin.core.user.application.command

import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity

data class UserCreateCommand(val socialAccount: SocialAccount) {

    fun toUserSocialAccountEntity(userSeq: Long): UserSocialAccountJpaEntity {
        return UserSocialAccountJpaEntity(
            userSeq = userSeq,
            provider = socialAccount.providerCode(),
            providerSubject = socialAccount.subject
        )
    }
}
