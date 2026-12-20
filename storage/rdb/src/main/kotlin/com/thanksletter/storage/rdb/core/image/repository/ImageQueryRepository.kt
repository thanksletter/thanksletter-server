package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity

interface ImageQueryRepository {
    fun existsByFileIdsForUpdate(fileIds: List<String>): Boolean

    fun findFileIdsByImageTypeAndFileIds(
        imageType: ImageType,
        fileIds: List<String>
    ): List<String>

    fun findFileIdsByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): List<String>

    fun findByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): List<ImageJpaEntity>

    fun findByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): List<ImageJpaEntity>
}
