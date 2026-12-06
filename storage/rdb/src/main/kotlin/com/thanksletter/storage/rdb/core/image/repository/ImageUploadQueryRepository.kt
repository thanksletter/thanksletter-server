package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity

interface ImageUploadQueryRepository {
    fun findByUserSeqAndFileIds(
        userSeq: Long,
        fileIds: List<String>
    ): List<ImageUploadJpaEntity>

    fun findByUserSeqAndFileIdsForUpdate(
        userSeq: Long,
        fileIds: List<String>
    ): List<ImageUploadJpaEntity>
}
