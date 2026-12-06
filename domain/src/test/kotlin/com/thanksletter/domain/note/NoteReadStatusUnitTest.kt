package com.thanksletter.domain.note

import com.thanksletter.domain.note.NoteReadStatus.Companion.NEW_PERIOD
import com.thanksletter.domain.note.NoteReadStatus.NEW
import com.thanksletter.domain.note.NoteReadStatus.READ
import com.thanksletter.domain.note.NoteReadStatus.UNREAD
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.time.Instant

class NoteReadStatusUnitTest : DescribeSpec(body = {
    val receivedAt = Instant.parse("2026-12-01T12:00:00Z")
    val oneSecond = Duration.ofSeconds(1)

    describe(name = "받은 쪽지 읽음 상태 판단") {
        context(name = "읽지 않았고 받은 지 7일에서 1초 모자라면") {
            it(name = "새 쪽지다.") {
                val status = NoteReadStatus.of(
                    receivedAt = receivedAt,
                    readAt = null,
                    now = receivedAt.plus(NEW_PERIOD).minus(oneSecond)
                )

                status shouldBe NEW
            }
        }

        context(name = "읽지 않았고 받은 지 정확히 7일이 지났으면") {
            it(name = "읽지 않은 지난 쪽지다.") {
                val status = NoteReadStatus.of(
                    receivedAt = receivedAt,
                    readAt = null,
                    now = receivedAt.plus(NEW_PERIOD)
                )

                status shouldBe UNREAD
            }
        }

        context(name = "받은 지 1초 만에 읽었으면") {
            it(name = "읽은 쪽지다.") {
                val status = NoteReadStatus.of(
                    receivedAt = receivedAt,
                    readAt = receivedAt.plus(oneSecond),
                    now = receivedAt.plus(oneSecond)
                )

                status shouldBe READ
            }
        }
    }
})
