package com.thanksletter.app.test.note.unittest

import com.thanksletter.app.core.note.facade.NoteRetentionFacade
import com.thanksletter.app.core.note.scheduler.NoteRetentionScheduler
import com.thanksletter.modules.lock.exception.LockTypeException
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk

class NoteRetentionSchedulerUnitTest : DescribeSpec({

    lateinit var noteRetentionFacade: NoteRetentionFacade
    lateinit var scheduler: NoteRetentionScheduler

    beforeEach {
        noteRetentionFacade = mockk()
        scheduler = NoteRetentionScheduler(noteRetentionFacade = noteRetentionFacade)
    }

    describe("쪽지 보관 기간 정리 예약 실행") {
        context("다른 서버가 이미 정리를 실행하고 있으면") {
            it("예외 없이 종료된다.") {
                every { noteRetentionFacade.deleteExpiredNotes(now = any()) } throws LockTypeException(
                    message = "같은 요청을 이미 처리하고 있습니다.",
                    cause = null
                )

                shouldNotThrowAny { scheduler.deleteExpiredNotes() }
            }
        }

        context("정리 중 다른 오류가 발생하면") {
            it("같은 예외가 발생한다.") {
                every { noteRetentionFacade.deleteExpiredNotes(now = any()) } throws IllegalStateException()

                shouldThrow<IllegalStateException> { scheduler.deleteExpiredNotes() }
            }
        }
    }
})
