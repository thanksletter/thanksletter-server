package com.thanksletter.storage.rdb.core.image.repository

import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity

interface ImageUploadCommandRepository {
    fun save(imageUpload: ImageUploadJpaEntity): ImageUploadJpaEntity

    fun deleteBySeqs(imageUploadSeqs: List<Long>): Long

    fun detachByFileIds(fileIds: List<String>): Long

    fun attachBySeqs(imageUploadSeqs: List<Long>): Long

    fun markForDeletionBySeqs(imageUploadSeqs: List<Long>): Long
}
