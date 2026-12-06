package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity

interface ImageCommandRepository {
    fun save(image: ImageJpaEntity): ImageJpaEntity

    fun deleteByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): Long

    fun deleteByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): Long
}
