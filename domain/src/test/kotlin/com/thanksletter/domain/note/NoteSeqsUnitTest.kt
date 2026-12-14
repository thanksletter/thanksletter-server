package com.thanksletter.domain.note

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class NoteSeqsUnitTest : DescribeSpec(body = {
    describe(name = "요청한 쪽지 식별자 포함 여부 확인") {
        context(name = "요청한 식별자 1, 2가 조회한 식별자 1, 2, 3에 모두 있으면") {
            it(name = "모두 포함한다.") {
                val noteSeqs = NoteSeqs(values = listOf(1L, 2L))

                val allIn = noteSeqs.isAllIn(foundNoteSeqs = listOf(1L, 2L, 3L))

                allIn shouldBe true
            }
        }

        context(name = "요청한 식별자 1, 2 중 2가 조회한 식별자 1에 없으면") {
            it(name = "모두 포함하지 않는다.") {
                val noteSeqs = NoteSeqs(values = listOf(1L, 2L))

                val allIn = noteSeqs.isAllIn(foundNoteSeqs = listOf(1L))

                allIn shouldBe false
            }
        }
    }
})
