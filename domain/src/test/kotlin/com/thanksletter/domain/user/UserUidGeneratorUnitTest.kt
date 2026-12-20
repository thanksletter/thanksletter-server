package com.thanksletter.domain.user

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch
import java.time.Duration
import java.time.Instant

class UserUidGeneratorUnitTest : DescribeSpec(body = {
    val generationCount = 1_000
    val createdAt = Instant.parse("2026-12-20T12:00:00Z")

    describe(name = "사용자 UID 생성") {
        context(name = "같은 시각에 여러 번 생성하면") {
            it(name = "영문 대문자와 숫자 6자리로 생성한다.") {
                val uids = List(size = generationCount) { UserUidGenerator.generate(createdAt = createdAt) }

                uids.forEach { it shouldMatch Regex(pattern = "[A-Z0-9]{6}") }
            }

            it(name = "앞 3자리는 같은 시간 값으로 생성한다.") {
                val uids = List(size = generationCount) { UserUidGenerator.generate(createdAt = createdAt) }

                uids.map { it.take(n = 3) }.toSet() shouldBe setOf("13A")
            }

            it(name = "뒤 3자리는 랜덤으로 생성한다.") {
                val uids = List(size = generationCount) { UserUidGenerator.generate(createdAt = createdAt) }

                uids.toSet() shouldHaveAtLeastSize generationCount / 2
            }
        }

        context(name = "6시간 이후에 생성하면") {
            it(name = "이전에 생성한 UID보다 뒤에 정렬된다.") {
                val uid = UserUidGenerator.generate(createdAt = createdAt)
                val laterUid = UserUidGenerator.generate(createdAt = createdAt + Duration.ofHours(6))

                uid shouldBeLessThan laterUid
            }
        }

        context(name = "중복이 아닌 UID를 생성하면") {
            it(name = "이미 사용 중인 UID를 건너뛰고 사용 중이 아닌 UID를 반환한다.") {
                val checkedUids = mutableListOf<String>()

                val uid = UserUidGenerator.generateUnique(createdAt = createdAt) { candidate ->
                    checkedUids.add(candidate)
                    checkedUids.size < 3
                }

                checkedUids.size shouldBe 3
                uid shouldBe checkedUids.last()
            }

            it(name = "10번 모두 사용 중이면 더 생성하지 않고 null을 반환한다.") {
                var attempts = 0

                val uid = UserUidGenerator.generateUnique(createdAt = createdAt) {
                    attempts++
                    true
                }

                uid.shouldBeNull()
                attempts shouldBe 10
            }
        }
    }
})
