package com.thanksletter.app.test.user.unittest

import com.thanksletter.app.core.user.application.RandomNicknameGenerator
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity.Companion.AUTHOR_NAME_MAX_LENGTH
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch

class RandomNicknameGeneratorUnitTest : DescribeSpec(body = {
    val generationCount = 1_000

    describe(name = "임의 닉네임 생성") {
        context(name = "여러 번 생성하면") {
            it(name = "한글 이름과 숫자 네 자리를 밑줄로 연결한다.") {
                val nicknames = List(size = generationCount) { RandomNicknameGenerator.generate() }

                nicknames.forEach { it shouldMatch Regex(pattern = "[가-힣]+_[0-9]{4}") }
            }

            it(name = "포스트잇 작성자 이름의 최대 길이를 초과하지 않는다.") {
                val nicknames = List(size = generationCount) { RandomNicknameGenerator.generate() }

                nicknames.forEach { it.length shouldBeLessThanOrEqual AUTHOR_NAME_MAX_LENGTH }
            }

            it(name = "서로 다른 닉네임을 생성한다.") {
                val nicknames = List(size = generationCount) { RandomNicknameGenerator.generate() }

                nicknames.toSet() shouldHaveAtLeastSize generationCount / 2
            }
        }
    }

    describe(name = "임의 닉네임 확인") {
        context(name = "생성한 닉네임이면") {
            it(name = "true를 반환한다.") {
                val nicknames = List(size = generationCount) { RandomNicknameGenerator.generate() }

                nicknames.all { RandomNicknameGenerator.isRandomNickname(nickname = it) } shouldBe true
            }
        }

        context(name = "사용자가 입력한 닉네임이면") {
            it(name = "false를 반환한다.") {
                RandomNicknameGenerator.isRandomNickname(nickname = "지민_1413") shouldBe false
            }
        }
    }
})
