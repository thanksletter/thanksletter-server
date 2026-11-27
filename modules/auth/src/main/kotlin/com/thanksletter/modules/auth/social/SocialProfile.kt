package com.thanksletter.modules.auth.social

data class SocialProfile(
    val nickname: String?,
    val profileImageUrl: String?,
    val email: String?,
    val gender: String?,
    val ageRange: String?,
    val birthday: String?,
    val birthdayType: String?
)
