package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity

interface NoteQueryRepository {
    fun findBySeqs(noteSeqs: List<Long>): List<NoteJpaEntity>
}
