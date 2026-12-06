package com.thanksletter.storage.rdb.core.image.repository

import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity
import com.thanksletter.storage.rdb.core.image.entity.QImageJpaEntity.imageJpaEntity as i
import com.thanksletter.storage.rdb.core.image.entity.QImageUploadJpaEntity.imageUploadJpaEntity as iu
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import java.time.LocalDateTime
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

    override fun findUnattachedCreatedBefore(
        createdBefore: LocalDateTime,
        size: Int
    ): List<ImageUploadJpaEntity> {
        return queryFactory.selectFrom(iu)
            .where(
                iu._createdAt.loe(createdBefore),
                JPAExpressions.selectOne()
                    .from(i)
                    .where(i.fileId.eq(iu.fileId))
                    .notExists()
            )
            .orderBy(iu._createdAt.asc())
            .limit(size.toLong())
            .fetch()
    }
}
