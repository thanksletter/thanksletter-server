package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity

interface NoteReportCommandRepository {
    fun save(noteReport: NoteReportJpaEntity): NoteReportJpaEntity
}
