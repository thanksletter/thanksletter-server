package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class NoteReportCommandJpaDao(
    private val entityManager: EntityManager
) : NoteReportCommandRepository {

    override fun save(noteReport: NoteReportJpaEntity): NoteReportJpaEntity {
        entityManager.persist(noteReport)
        return noteReport
    }
}
