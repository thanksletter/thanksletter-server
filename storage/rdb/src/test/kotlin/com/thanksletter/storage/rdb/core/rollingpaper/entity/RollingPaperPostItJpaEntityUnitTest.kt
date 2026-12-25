package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.YELLOW
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.M
import io.kotest.assertions.assertSoftly
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.LocalDateTime

class RollingPaperPostItJpaEntityUnitTest : DescribeSpec(body = {
    val deletedAt = Instant.parse("2026-11-30T12:00:00Z")

    fun createPostIt(
        seq: Long?,
        hiddenAt: LocalDateTime?
    ): RollingPaperPostItJpaEntity {
        return RollingPaperPostItJpaEntity(
            seq = seq,
            postItId = "postIt0001",
            rollingPaperSeq = 10L,
            authorUserSeq = 1L,
            authorName = "작성자",
            _content = "고마워요",
            _colorCode = YELLOW,
            _displayStyle = NOTE,
            _textSize = M,
            _positionX = 0,
            _positionY = 0,
            _width = 100,
            _height = 100,
            _rotation = 0,
            hiddenAt = hiddenAt
        )
    }

    describe(name = "포스트잇 숨김 확인") {
        context(name = "숨김 시각이 있으면") {
            it(name = "숨긴 포스트잇으로 판단한다.") {
                val postIt = createPostIt(
                    seq = null,
                    hiddenAt = LocalDateTime.parse("2026-11-30T12:00:00")
                )

                val hidden = postIt.isHidden()

                hidden shouldBe true
            }
        }

        context(name = "숨김 시각이 없으면") {
            it(name = "숨긴 포스트잇으로 판단하지 않는다.") {
                val postIt = createPostIt(
                    seq = null,
                    hiddenAt = null
                )

                val hidden = postIt.isHidden()

                hidden shouldBe false
            }
        }
    }

    describe(name = "포스트잇 도메인 객체 변환") {
        context(name = "삭제한 포스트잇이면") {
            it(name = "삭제 여부, 삭제 시각, 삭제한 사용자를 그대로 전달한다.") {
                val postIt = createPostIt(
                    seq = 100L,
                    hiddenAt = null
                )
                postIt.delete(
                    deleterUserSeq = 2L,
                    deletedAt = deletedAt
                )

                val converted = postIt.toEntity()

                assertSoftly {
                    converted.seq shouldBe 100L
                    converted.deleted shouldBe true
                    converted.deletedAt shouldBe deletedAt
                    converted.deleterUserSeq shouldBe 2L
                }
            }
        }
    }
})
