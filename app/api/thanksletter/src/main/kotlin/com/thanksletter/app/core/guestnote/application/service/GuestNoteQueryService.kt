package com.thanksletter.app.core.guestnote.application.service

import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.dto.query.GuestNotePreviewDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_LOCKED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.persistence.GuestNoteOpenQueryRepository
import com.thanksletter.app.core.guestnote.persistence.GuestNoteSummaryQueryRepository
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteSentSummaryDto
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class GuestNoteQueryService(
    private val guestNoteOpenQueryRepository: GuestNoteOpenQueryRepository,
    private val guestNoteSummaryQueryRepository: GuestNoteSummaryQueryRepository,
    private val guestNoteQueryRepository: GuestNoteQueryRepository,
    private val userQueryService: UserQueryUseCase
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

    @Transactional(readOnly = true)
    override fun existsGuestNoteByGuestNoteSeqAndPasswordHash(
        guestNoteSeq: Long,
        passwordHash: String?
    ): Boolean {
        return guestNoteQueryRepository.existsByGuestNoteSeqAndPasswordHash(
            guestNoteSeq = guestNoteSeq,
            passwordHash = passwordHash
        )
    }

    @Transactional(readOnly = true)
    override fun findGuestNotePreviewByLinkToken(
        linkToken: String,
        now: Instant
    ): GuestNotePreviewDto {
        val guestNote = guestNoteOpenQueryRepository.findByLinkToken(linkToken = linkToken)
            ?: throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)
        val expired = GuestNoteLinkPolicy.isExpired(
            expiresAt = guestNote.expiresAt.toInstant(UTC),
            now = now.truncatedTo(SECONDS)
        )
        if (expired) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)
        }
        val sender = userQueryService.findUserPreviewByUserSeq(userSeq = guestNote.senderUserSeq)
        return GuestNotePreviewDto(
            senderNickname = sender.nickname,
            senderProfileImageUrl = sender.profileImageUrl
        )
    }

    @Transactional(readOnly = true)
    override fun findSentGuestNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor,
        now: Instant
    ): List<GuestNoteSentSummaryDto> {
        return guestNoteSummaryQueryRepository.findSentBySenderUserSeqAndCursor(
            senderUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit,
            now = LocalDateTime.ofInstant(now.truncatedTo(SECONDS), UTC)
        )
    }
}
