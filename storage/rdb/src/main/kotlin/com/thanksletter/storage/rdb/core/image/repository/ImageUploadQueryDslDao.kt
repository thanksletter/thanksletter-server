package com.thanksletter.storage.rdb.core.image.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity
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

    override fun findBySeqsForUpdate(imageUploadSeqs: List<Long>): List<ImageUploadJpaEntity> {
        return queryFactory.selectFrom(iu)
            .where(iu.seq.`in`(imageUploadSeqs))
            .orderBy(iu.seq.asc())
            .setLockMode(PESSIMISTIC_WRITE)
            .fetch()
    }

    override fun findUnattachedSeqsCreatedBefore(
        afterSeq: Long,
        createdBefore: LocalDateTime,
        size: Int
    ): List<Long> {
        // 선점한 뒤 파일 삭제에 실패한 건도 다음 실행에서 다시 조회한다.
        return queryFactory.select(iu.seq)
            .from(iu)
            .where(
                iu.seq.gt(afterSeq),
                iu._attached.isFalse,
                iu._createdAt.loe(createdBefore)
            )
            .orderBy(iu.seq.asc())
            .limit(size.toLong())
            .fetch()
    }
}
