package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class ImageUploadCommandJpaDao(
    private val entityManager: EntityManager
) : ImageUploadCommandRepository {

    override fun save(imageUpload: ImageUploadJpaEntity): ImageUploadJpaEntity {
        entityManager.persist(imageUpload)
        return imageUpload
    }
}
