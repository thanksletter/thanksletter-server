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
            .where(iu.seq.`in`(imageUploadSeqs), iu._deleted.isTrue)
            .execute()
    }

    override fun detachByFileIds(fileIds: List<String>): Long {
        if (fileIds.isEmpty()) {
            return 0
        }
        return queryFactory.update(iu)
            .set(iu._attached, false)
            .where(iu.fileId.`in`(fileIds))
            .execute()
    }

    override fun attachBySeqs(imageUploadSeqs: List<Long>): Long {
        return queryFactory.update(iu)
            .set(iu._attached, true)
            .where(
                iu.seq.`in`(imageUploadSeqs),
                iu._attached.isFalse,
                iu._deleted.isFalse
            )
            .execute()
    }

    override fun markForDeletionBySeqs(imageUploadSeqs: List<Long>): Long {
        return queryFactory.update(iu)
            .set(iu._deleted, true)
            .where(
                iu.seq.`in`(imageUploadSeqs),
                iu._attached.isFalse
            )
            .execute()
    }
}
