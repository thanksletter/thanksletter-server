package com.thanksletter.app.core.user.application

import java.security.SecureRandom

object RandomNicknameGenerator {

    private const val NUMBER_BOUND = 10_000
    private const val NUMBER_LENGTH = 4
    private val ADJECTIVES = listOf(
        "배부른",
        "행복한",
        "다정한",
        "포근한",
        "씩씩한",
        "느긋한",
        "용감한",
        "상냥한",
        "졸린",
        "신난",
        "귀여운",
        "따뜻한",
        "명랑한",
        "수줍은",
        "반가운",
        "고마운"
    )
    private val ANIMALS = listOf(
        "토끼",
        "판다",
        "여우",
        "사슴",
        "수달",
        "참새",
        "펭귄",
        "고래",
        "하마",
        "오리",
        "양",
        "곰",
        "거북",
        "물개",
        "기린",
        "담비"
    )
    private val RANDOM_NICKNAME_PATTERN = Regex(
        pattern = "(${ADJECTIVES.joinToString(separator = "|")})(${ANIMALS.joinToString(separator = "|")})_[0-9]{$NUMBER_LENGTH}"
    )
    private val secureRandom = SecureRandom()

    fun generate(): String {
        val adjective = ADJECTIVES[secureRandom.nextInt(ADJECTIVES.size)]
        val animal = ANIMALS[secureRandom.nextInt(ANIMALS.size)]
        val number = secureRandom.nextInt(NUMBER_BOUND).toString().padStart(
            length = NUMBER_LENGTH,
            padChar = '0'
        )
        return "$adjective${animal}_$number"
    }

    fun isRandomNickname(nickname: String): Boolean {
        return RANDOM_NICKNAME_PATTERN.matches(input = nickname)
    }
}
