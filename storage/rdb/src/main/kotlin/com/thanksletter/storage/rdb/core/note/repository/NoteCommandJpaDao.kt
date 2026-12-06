package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class NoteCommandJpaDao(
    private val entityManager: EntityManager
) : NoteCommandRepository {

    override fun save(note: NoteJpaEntity): NoteJpaEntity {
        entityManager.persist(note)
        return note
    }
}
