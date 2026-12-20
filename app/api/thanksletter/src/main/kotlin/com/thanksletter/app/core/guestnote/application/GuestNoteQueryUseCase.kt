package com.thanksletter.app.core.guestnote.application

import com.thanksletter.app.core.guestnote.application.dto.GuestNotePreviewDto
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import java.time.Instant

interface GuestNoteQueryUseCase {
    fun findOpenableGuestNoteByLinkToken(
        linkToken: String,
        now: Instant
    ): GuestNoteOpenDto

    fun findGuestNotePreviewByLinkToken(
        linkToken: String,
        now: Instant
    ): GuestNotePreviewDto
}
