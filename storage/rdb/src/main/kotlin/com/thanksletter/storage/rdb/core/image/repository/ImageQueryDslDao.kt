package com.thanksletter.storage.rdb.core.image.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity
import com.thanksletter.storage.rdb.core.image.entity.QImageJpaEntity.imageJpaEntity as i
import org.springframework.stereotype.Repository

@Repository
internal class ImageQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : ImageQueryRepository {

    override fun findByFileIds(fileIds: List<String>): List<ImageJpaEntity> {
        if (fileIds.isEmpty()) {
            return emptyList()
        }
        return queryFactory.selectFrom(i)
            .where(
                i.fileId.`in`(fileIds),
                i._deleted.isFalse
            )
            .fetch()
    }

    override fun findByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): List<ImageJpaEntity> {
        return queryFactory.selectFrom(i)
            .where(
                i.imageType.eq(imageType),
                i.targetSeq.eq(targetSeq),
                i._deleted.isFalse
            )
            .orderBy(i.sortOrder.asc())
            .fetch()
    }
}
