package com.thanksletter.storage.rdb.core.image.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity
import com.thanksletter.storage.rdb.core.image.entity.QImageUploadJpaEntity.imageUploadJpaEntity as iu
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import org.springframework.stereotype.Repository

@Repository
internal class ImageUploadQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : ImageUploadQueryRepository {

    override fun findByUserSeqAndFileIds(
        userSeq: Long,
        fileIds: List<String>
    ): List<ImageUploadJpaEntity> {
        if (fileIds.isEmpty()) {
            return emptyList()
        }
        return queryFactory.selectFrom(iu)
            .where(
                iu.userSeq.eq(userSeq),
                iu.fileId.`in`(fileIds),
                iu._deleted.isFalse
            )
            .fetch()
    }

    override fun findByUserSeqAndFileIdsForUpdate(
        userSeq: Long,
        fileIds: List<String>
    ): List<ImageUploadJpaEntity> {
        if (fileIds.isEmpty()) {
            return emptyList()
        }
        return queryFactory.selectFrom(iu)
            .where(
                iu.userSeq.eq(userSeq),
                iu.fileId.`in`(fileIds),
                iu._deleted.isFalse
            )
            .orderBy(iu.fileId.asc())
            .setLockMode(PESSIMISTIC_WRITE)
            .fetch()
    }
}
