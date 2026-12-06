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

    describe(name = "받은 쪽지 휴지통 이동") {
        context(name = "처음 옮기면") {
            it(name = "옮긴 시각을 UTC로 저장한다.") {
                val note = createNote()

                note.moveToTrash(trashedAt = readAt)

                note.recipientTrashedAt shouldBe LocalDateTime.ofInstant(readAt, UTC)
            }
        }

        context(name = "옮긴 뒤 1시간 지나 다시 옮기면") {
            it(name = "처음 옮긴 시각을 유지한다.") {
                val note = createNote()
                note.moveToTrash(trashedAt = readAt)

                note.moveToTrash(trashedAt = readAt.plus(Duration.ofHours(1)))

                note.recipientTrashedAt shouldBe LocalDateTime.ofInstant(readAt, UTC)
            }
        }
    }
})
