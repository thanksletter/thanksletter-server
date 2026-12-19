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

    override fun changeTargetByImageTypeAndTargetSeq(
        fromImageType: ImageType,
        fromTargetSeq: Long,
        toImageType: ImageType,
        toTargetSeq: Long
    ): Long {
        return queryFactory.update(i)
            .set(i.imageType, toImageType)
            .set(i.targetSeq, toTargetSeq)
            .where(
                i.imageType.eq(fromImageType),
                i.targetSeq.eq(fromTargetSeq),
                i._deleted.isFalse
            )
            .execute()
    }
}
