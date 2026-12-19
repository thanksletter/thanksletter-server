package com.thanksletter.storage.rdb.core.guestnote.repository

import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteCommandJpaDao(
    private val entityManager: EntityManager
) : GuestNoteCommandRepository {

    override fun save(guestNote: GuestNoteJpaEntity): GuestNoteJpaEntity {
        entityManager.persist(guestNote)
        return guestNote
    }
}
