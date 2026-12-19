package com.thanksletter.app.core.guestnote.persistence

import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteTransferDto

interface GuestNoteTransferQueryRepository {
    fun findByGuestNoteSeq(guestNoteSeq: Long): GuestNoteTransferDto?
}
