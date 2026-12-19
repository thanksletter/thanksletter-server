package com.thanksletter.app.core.guestnote.persistence

import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto

interface GuestNoteOpenQueryRepository {
    fun findByLinkToken(linkToken: String): GuestNoteOpenDto?
}
