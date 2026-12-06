package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity

interface NoteQueryRepository {
    fun findBySeq(noteSeq: Long): NoteJpaEntity?
}
