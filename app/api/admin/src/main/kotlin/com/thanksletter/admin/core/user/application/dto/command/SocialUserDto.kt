package com.thanksletter.admin.core.user.application.dto.command

import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile

class SocialUserDto(
    val socialAccount: SocialAccount,
    val socialProfile: SocialProfile
)
