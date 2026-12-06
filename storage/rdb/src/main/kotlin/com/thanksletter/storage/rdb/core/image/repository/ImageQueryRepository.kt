package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity

interface ImageQueryRepository {
    fun findByFileIds(fileIds: List<String>): List<ImageJpaEntity>

    fun findByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): List<ImageJpaEntity>
}
