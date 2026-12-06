package com.thanksletter.storage.rdb.core.note.entity

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC

class NoteJpaEntityUnitTest : DescribeSpec(body = {
    val senderUserSeq = 1L
    val recipientUserSeq = 2L
    val readAt = Instant.parse("2026-12-01T12:00:00Z")

    fun createNote(): NoteJpaEntity {
        return NoteJpaEntity(
            senderUserSeq = senderUserSeq,
            recipientUserSeq = recipientUserSeq,
            content = "고마워",
            signature = "지민"
        )
    }

    describe(name = "받은 사람 확인") {
        context(name = "받은 사람이면") {
            it(name = "받은 쪽지다.") {
                val note = createNote()

                note.isReceivedBy(userSeq = recipientUserSeq) shouldBe true
            }
        }

        context(name = "보낸 사람이면") {
            it(name = "받은 쪽지가 아니다.") {
                val note = createNote()

                note.isReceivedBy(userSeq = senderUserSeq) shouldBe false
            }
        }
    }

    describe(name = "쪽지 읽음 처리") {
        context(name = "처음 읽으면") {
            it(name = "읽은 시각을 UTC로 저장한다.") {
                val note = createNote()

                note.read(readAt = readAt)

                note.readAt shouldBe LocalDateTime.ofInstant(readAt, UTC)
            }
        }

        context(name = "읽은 뒤 1시간 지나 다시 읽으면") {
            it(name = "처음 읽은 시각을 유지한다.") {
                val note = createNote()
                note.read(readAt = readAt)

                note.read(readAt = readAt.plus(Duration.ofHours(1)))

                note.readAt shouldBe LocalDateTime.ofInstant(readAt, UTC)
            }
        }
    }
})
