package com.thanksletter.storage.rdb.core.image.entity

import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "image")
class ImageJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "image_type")
    val imageType: ImageType,

    @Column(name = "target_seq")
    val targetSeq: Long,

    @Column(name = "sort_order")
    val sortOrder: Int,

    @Column(name = "object_key")
    val objectKey: String,

    @Column(name = "file_id")
    val fileId: String,

    @Column(name = "content_type")
    val contentType: String,

    @Column(name = "file_size")
    val fileSize: Long
) : BaseEntity()
