package com.thanksletter.external.oauth.kakao.dto.query

data class KakaoUserDto(
    val id: String,
    val nickname: String?,
    val profileImageUrl: String?,
    val email: String?,
    val gender: String?,
    val ageRange: String?,
    val birthday: String?,
    val birthdayType: String?
)
