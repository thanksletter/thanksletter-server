package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity
import java.time.LocalDateTime

interface ImageUploadQueryRepository {
    fun findByUserSeqAndFileIds(
        userSeq: Long,
        fileIds: List<String>
    ): List<ImageUploadJpaEntity>

    fun findByUserSeqAndFileIdsForUpdate(
        userSeq: Long,
        fileIds: List<String>
    ): List<ImageUploadJpaEntity>

    fun findUnattachedCreatedBefore(
        createdBefore: LocalDateTime,
        size: Int
    ): List<ImageUploadJpaEntity>
}
