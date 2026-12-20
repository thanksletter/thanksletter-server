package com.thanksletter.domain.user

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class NicknameShortenerUnitTest : DescribeSpec(body = {
    val maxLength = 10

    describe(name = "닉네임 길이 제한") {
        context(name = "최대 길이와 같은 닉네임이면") {
            it(name = "그대로 반환한다.") {
                val nickname = NicknameShortener.shorten(
                    nickname = "가나다라마바사아자😀",
                    maxLength = maxLength
                )

                nickname shouldBe "가나다라마바사아자😀"
            }
        }

        context(name = "최대 길이보다 긴 닉네임이면") {
            it(name = "이모지를 한 글자로 계산해 앞부분만 반환한다.") {
                val nickname = NicknameShortener.shorten(
                    nickname = "😀".repeat(n = 11),
                    maxLength = maxLength
                )

                nickname shouldBe "😀".repeat(n = 10)
            }
        }

        context(name = "앞뒤에 공백이 있으면") {
            it(name = "공백을 제거한 뒤 길이를 계산한다.") {
                val nickname = NicknameShortener.shorten(
                    nickname = "  가나다라마바사아자차  ",
                    maxLength = maxLength
                )

                nickname shouldBe "가나다라마바사아자차"
            }
        }

        context(name = "줄인 닉네임이 공백으로 끝나면") {
            it(name = "끝의 공백을 제거한다.") {
                val nickname = NicknameShortener.shorten(
                    nickname = "가나다라마바사아자 차카",
                    maxLength = maxLength
                )

                nickname shouldBe "가나다라마바사아자"
            }
        }
    }
})
