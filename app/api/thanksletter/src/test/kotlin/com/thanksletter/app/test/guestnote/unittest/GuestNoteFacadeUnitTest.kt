package com.thanksletter.app.test.guestnote.unittest

import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.facade.GuestNotePasswordVerifier
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.time.LocalDateTime

class GuestNoteFacadeUnitTest : DescribeSpec(body = {
    val guestNoteSeq = 10L
    val passwordHash = "verified-hash"
    val sentAt = LocalDateTime.of(2026, 12, 19, 12, 0)
    val guestNote = GuestNoteOpenDto(
        guestNoteSeq = guestNoteSeq,
        senderUserSeq = 1L,
        senderNickname = "지민",
        content = "변경 전 본문",
        signature = "지민",
        passwordHash = passwordHash,
        failedAttemptCount = 0,
        lockedUntil = null,
        sentAt = sentAt,
        expiresAt = sentAt.plusDays(30),
        acceptedNoteSeq = null
    )

    describe(name = "비회원 쪽지 열람") {
        context(name = "비밀번호를 확인한 뒤 사진을 조회하는 동안 쪽지가 변경되면") {
            it(name = "GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생한다.") {
                val verifier = mockk<GuestNotePasswordVerifier>()
                val imageQueryService = mockk<ImageQueryUseCase>()
                val guestNoteQueryService = mockk<GuestNoteQueryUseCase>()
                var passwordChanged = false
                every {
                    verifier.findVerifiedGuestNote(
                        linkToken = any(),
                        password = any(),
                        verifiedAt = any()
                    )
                } returns guestNote
                every {
                    imageQueryService.findImagesByImageTypeAndTargetSeq(
                        imageType = GUEST_NOTE,
                        targetSeq = guestNoteSeq
                    )
                } answers {
                    passwordChanged = true
                    emptyList()
                }
                every {
                    guestNoteQueryService.existsGuestNoteByGuestNoteSeqAndPasswordHash(
                        guestNoteSeq = guestNoteSeq,
                        passwordHash = passwordHash
                    )
                } answers { !passwordChanged }
                val facade = GuestNoteFacade(
                    guestNoteCommandService = mockk(),
                    guestNoteQueryService = guestNoteQueryService,
                    guestNotePasswordVerifier = verifier,
                    imageQueryService = imageQueryService,
                    imageFileStorageService = mockk(),
                    lockExecutor = mockk()
                )

                val exception = shouldThrow<GuestNoteTypeException> {
                    facade.openGuestNote(
                        command = GuestNoteOpenCommand(
                            linkToken = "aB3dE5fG7hJ9kL2mN4pQ6rS8tU0vW1xY",
                            password = "pass1234",
                            openedAt = Instant.parse("2026-12-19T12:00:00Z")
                        )
                    )
                }

                exception.codeAndMessage shouldBe GUEST_NOTE_PASSWORD_MISMATCH
            }
        }
    }
})
