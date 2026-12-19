package com.thanksletter.app.core.guestnote.application.service

import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_LOCKED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.persistence.GuestNoteOpenQueryRepository
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy
import java.time.Instant
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class GuestNoteQueryService(
    private val guestNoteOpenQueryRepository: GuestNoteOpenQueryRepository
) : GuestNoteQueryUseCase {

    @Transactional(readOnly = true)
    override fun findOpenableGuestNoteByLinkToken(
        linkToken: String,
        now: Instant
    ): GuestNoteOpenDto {
        val guestNote = guestNoteOpenQueryRepository.findByLinkToken(linkToken = linkToken)
            ?: throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)
        val checkedAt = now.truncatedTo(SECONDS)
        val expired = GuestNoteLinkPolicy.isExpired(
            expiresAt = guestNote.expiresAt.toInstant(UTC),
            now = checkedAt
        )
        if (expired) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_EXPIRED)
        }
        val locked = GuestNoteLockPolicy.isLocked(
            lockedUntil = guestNote.lockedUntil?.toInstant(UTC),
            now = checkedAt
        )
        if (locked) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_LOCKED)
        }
        return guestNote
    }
}
