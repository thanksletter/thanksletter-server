package com.thanksletter.storage.rdb.core.image.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity
import com.thanksletter.storage.rdb.core.image.entity.QImageUploadJpaEntity.imageUploadJpaEntity as iu
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class ImageUploadCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : ImageUploadCommandRepository {

    override fun save(imageUpload: ImageUploadJpaEntity): ImageUploadJpaEntity {
        entityManager.persist(imageUpload)
        return imageUpload
    }

    override fun deleteBySeqs(imageUploadSeqs: List<Long>): Long {
        return queryFactory.delete(iu)
            .where(iu.seq.`in`(imageUploadSeqs))
            .execute()
    }
}
