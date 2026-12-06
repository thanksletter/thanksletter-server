package com.thanksletter.storage.rdb.core.image.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity
import com.thanksletter.storage.rdb.core.image.entity.QImageJpaEntity.imageJpaEntity as i
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class ImageCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : ImageCommandRepository {

    override fun save(image: ImageJpaEntity): ImageJpaEntity {
        entityManager.persist(image)
        return image
    }

    override fun deleteByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): Long {
        return queryFactory.delete(i)
            .where(
                i.imageType.eq(imageType),
                i.targetSeq.eq(targetSeq)
            )
            .execute()
    }

    override fun deleteByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): Long {
        return queryFactory.delete(i)
            .where(
                i.imageType.eq(imageType),
                i.targetSeq.`in`(targetSeqs)
            )
            .execute()
    }
}
