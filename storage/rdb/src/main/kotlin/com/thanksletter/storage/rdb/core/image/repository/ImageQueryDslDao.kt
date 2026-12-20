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

    override fun existsByFileIds(fileIds: List<String>): Boolean {
        if (fileIds.isEmpty()) {
            return false
        }
        return queryFactory.selectOne()
            .from(i)
            .where(i.fileId.`in`(fileIds))
            .fetchFirst() != null
    }

    override fun findFileIdsByImageTypeAndFileIds(
        imageType: ImageType,
        fileIds: List<String>
    ): List<String> {
        if (fileIds.isEmpty()) {
            return emptyList()
        }
        return queryFactory.select(i.fileId)
            .from(i)
            .where(
                i.imageType.eq(imageType),
                i.fileId.`in`(fileIds)
            )
            .fetch()
    }

    override fun findFileIdsByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): List<String> {
        if (targetSeqs.isEmpty()) {
            return emptyList()
        }
        return queryFactory.select(i.fileId)
            .from(i)
            .where(
                i.imageType.eq(imageType),
                i.targetSeq.`in`(targetSeqs)
            )
            .fetch()
    }

    override fun findByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): List<ImageJpaEntity> {
        if (targetSeqs.isEmpty()) {
            return emptyList()
        }
        return queryFactory.selectFrom(i)
            .where(
                i.imageType.eq(imageType),
                i.targetSeq.`in`(targetSeqs)
            )
            .orderBy(i.sortOrder.asc())
            .fetch()
    }

    override fun findByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): List<ImageJpaEntity> {
        return queryFactory.selectFrom(i)
            .where(
                i.imageType.eq(imageType),
                i.targetSeq.eq(targetSeq)
            )
            .orderBy(i.sortOrder.asc())
            .fetch()
    }
}
