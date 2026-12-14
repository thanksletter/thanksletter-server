package com.thanksletter.app.test.image.unittest

import com.thanksletter.app.core.image.application.FileIdGenerator
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.util.UUID

class FileIdGeneratorUnitTest : DescribeSpec(body = {
    val createdAt = Instant.parse("2026-12-06T12:00:00Z")

    describe(name = "파일 ID 생성") {
        context(name = "생성 시각을 주면") {
            it(name = "UUID 버전 7 형식으로 만든다.") {
                val uuid = UUID.fromString(FileIdGenerator.generate(createdAt = createdAt))

                uuid.version() shouldBe 7
                uuid.variant() shouldBe 2
            }

            it(name = "앞 48비트에 생성 시각을 밀리초로 담는다.") {
                val uuid = UUID.fromString(FileIdGenerator.generate(createdAt = createdAt))

                uuid.mostSignificantBits.ushr(16) shouldBe createdAt.toEpochMilli()
            }
        }

        context(name = "1밀리초 뒤에 생성하면") {
            it(name = "문자열 순서로 뒤에 온다.") {
                val first = FileIdGenerator.generate(createdAt = createdAt)
                val second = FileIdGenerator.generate(createdAt = createdAt.plusMillis(1))

                (first < second) shouldBe true
            }
        }
    }
})
