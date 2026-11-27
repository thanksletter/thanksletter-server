package com.thanksletter.modules.auth

data class JwtProperties(
    val secretKey: String,
    val payloadSecretKey: String,
    val salt: String,
    val accessExpiredTime: Int,
    val refreshExpiredTime: Int
)
