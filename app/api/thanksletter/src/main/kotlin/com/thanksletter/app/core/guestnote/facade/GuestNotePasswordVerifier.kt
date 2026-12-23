package com.thanksletter.app.core.guestnote.facade

import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNotePasswordFailureCommand
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.modules.lock.DistributedLock
import java.time.Instant
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class GuestNotePasswordVerifier(
    private val guestNoteCommandService: GuestNoteCommandUseCase,
    private val guestNoteQueryService: GuestNoteQueryUseCase,
    private val passwordEncoder: PasswordEncoder
) {

    @DistributedLock(
        name = "guest-note-open",
        keys = ["#linkToken"],
        waitTime = 3
    )
    fun findVerifiedGuestNote(
        linkToken: String,
        password: String?,
        verifiedAt: Instant
    ): GuestNoteOpenDto {
        return findGuestNoteByPassword(
            linkToken = linkToken,
            password = password,
            verifiedAt = verifiedAt
        )
    }

    private fun findGuestNoteByPassword(
        linkToken: String,
        password: String?,
        verifiedAt: Instant
    ): GuestNoteOpenDto {
        val guestNote = guestNoteQueryService.findOpenableGuestNoteByLinkToken(
            linkToken = linkToken,
            now = verifiedAt
        )
        if (guestNote.passwordHash == null) {
            return guestNote
        }
        if (password == null) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH)
        }
        val matched = passwordEncoder.matches(
            password,
            guestNote.passwordHash
        )
        if (!matched) {
            guestNoteCommandService.recordGuestNotePasswordFailure(
                command = GuestNotePasswordFailureCommand(
                    guestNoteSeq = guestNote.guestNoteSeq,
                    failedAt = verifiedAt
                )
            )
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH)
        }
        if (0 < guestNote.failedAttemptCount) {
            guestNoteCommandService.resetGuestNotePasswordFailures(
                guestNoteSeq = guestNote.guestNoteSeq,
                resetAt = verifiedAt
            )
        }
        return guestNote
    }
}
