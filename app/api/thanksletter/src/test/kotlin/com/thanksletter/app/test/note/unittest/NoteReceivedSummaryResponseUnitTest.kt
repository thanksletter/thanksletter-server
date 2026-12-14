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

    fun createNote(contentHead: String): NoteReceivedSummaryDto {
        return NoteReceivedSummaryDto(
            noteSeq = 1L,
            senderUserSeq = 2L,
            senderNickname = "지민",
            contentHead = contentHead,
            hasPhoto = true,
            receivedAt = receivedAt,
            readAt = null
        )
    }

    describe(name = "받은 쪽지 목록 응답 생성") {
        context(name = "읽지 않았고 받은 지 1시간 지났으면") {
            it(name = "받은 시각을 UTC로 응답하고 새 쪽지 상태로 응답한다.") {
                val response = NoteReceivedSummaryResponse.of(
                    note = createNote(contentHead = "고마워"),
                    now = now
                )

                response.receivedAt shouldBe Instant.parse("2026-12-01T12:00:00Z")
                response.status shouldBe NEW
                response.hasPhoto shouldBe true
            }
        }
    }
})
