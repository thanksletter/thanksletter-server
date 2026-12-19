package com.thanksletter.storage.rdb.core.guestnote.repository

import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity

interface GuestNoteCommandRepository {
    fun save(guestNote: GuestNoteJpaEntity): GuestNoteJpaEntity
}
