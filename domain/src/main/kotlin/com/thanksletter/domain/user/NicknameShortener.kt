package com.thanksletter.domain.user

object NicknameShortener {

    fun shorten(
        nickname: String,
        maxLength: Int
    ): String {
        val trimmedNickname = nickname.trim()
        if (trimmedNickname.codePointCount(0, trimmedNickname.length) <= maxLength) {
            return trimmedNickname
        }
        val endIndex = trimmedNickname.offsetByCodePoints(0, maxLength)
        return trimmedNickname.substring(
            startIndex = 0,
            endIndex = endIndex
        ).trimEnd()
    }
}
