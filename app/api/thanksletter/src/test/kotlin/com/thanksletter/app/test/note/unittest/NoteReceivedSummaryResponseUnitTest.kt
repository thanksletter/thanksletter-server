package com.thanksletter.app.test.note.unittest

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.presentation.response.NoteReceivedSummaryResponse
import com.thanksletter.domain.note.NoteReadStatus.NEW
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.LocalDateTime

class NoteReceivedSummaryResponseUnitTest : DescribeSpec(body = {
    val receivedAt = LocalDateTime.of(2026, 12, 1, 12, 0)
    val now = Instant.parse("2026-12-01T13:00:00Z")

    fun createNote(content: String): NoteReceivedSummaryDto {
        return NoteReceivedSummaryDto(
            noteSeq = 1L,
            senderUserSeq = 2L,
            senderNickname = "지민",
            content = content,
            receivedAt = receivedAt,
            readAt = null
        )
    }

    describe(name = "받은 쪽지 목록 응답 생성") {
        context(name = "본문이 40자이면") {
            it(name = "본문 전체를 미리 보기로 응답한다.") {
                val content = "가".repeat(n = 40)

                val response = NoteReceivedSummaryResponse.of(
                    note = createNote(content = content),
                    now = now
                )

                response.preview shouldBe content
            }
        }

        context(name = "본문이 이모지 41개이면") {
            it(name = "앞의 이모지 40개를 미리 보기로 응답한다.") {
                val response = NoteReceivedSummaryResponse.of(
                    note = createNote(content = "😀".repeat(n = 41)),
                    now = now
                )

                response.preview shouldBe "😀".repeat(n = 40)
            }
        }

        context(name = "읽지 않았고 받은 지 1시간 지났으면") {
            it(name = "받은 시각을 UTC로 응답하고 새 쪽지 상태로 응답한다.") {
                val response = NoteReceivedSummaryResponse.of(
                    note = createNote(content = "고마워"),
                    now = now
                )

                response.receivedAt shouldBe Instant.parse("2026-12-01T12:00:00Z")
                response.status shouldBe NEW
            }
        }
    }
})
