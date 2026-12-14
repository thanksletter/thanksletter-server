package com.thanksletter.storage.rdb.core.image.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "image_upload")
class ImageUploadJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Column(name = "file_id")
    val fileId: String,

    @Column(name = "object_key")
    val objectKey: String,

    @Column(name = "content_type")
    val contentType: String,

    @Column(name = "file_size")
    val fileSize: Long,

    @Column(name = "attached")
    private var _attached: Boolean = false
) : BaseEntity() {

    val attached: Boolean
        get() = _attached

    fun attach() {
        _attached = true
    }

    fun markForDeletion() {
        _deleted = true
    }
}
