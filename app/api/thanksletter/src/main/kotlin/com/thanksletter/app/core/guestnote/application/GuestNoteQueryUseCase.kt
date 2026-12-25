package com.thanksletter.app.core.guestnote.application

import com.thanksletter.app.core.guestnote.application.dto.query.GuestNotePreviewDto
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteSentSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface GuestNoteQueryUseCase {
    fun findOpenableGuestNoteByLinkToken(
        linkToken: String,
        now: Instant
    ): GuestNoteOpenDto

    fun existsGuestNoteByGuestNoteSeqAndPasswordHash(
        guestNoteSeq: Long,
        passwordHash: String?
    ): Boolean

    fun findGuestNotePreviewByLinkToken(
        linkToken: String,
        now: Instant
    ): GuestNotePreviewDto

    fun findSentGuestNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor,
        now: Instant
    ): List<GuestNoteSentSummaryDto>
}
