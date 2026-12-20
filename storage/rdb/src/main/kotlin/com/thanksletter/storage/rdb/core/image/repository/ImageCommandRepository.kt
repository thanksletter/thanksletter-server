package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity

interface ImageCommandRepository {
    fun save(image: ImageJpaEntity): ImageJpaEntity

    fun deleteByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): Long

    fun changeTargetByImageTypeAndTargetSeq(
        fromImageType: ImageType,
        fromTargetSeq: Long,
        toImageType: ImageType,
        toTargetSeq: Long
    ): Long
}
