package com.thanksletter.storage.rdb.core.shorturl.entity

import com.thanksletter.domain.shorturl.ShortUrlTargetType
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
@Table(name = "short_url")
class ShortUrlJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "code")
    val code: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type")
    val targetType: ShortUrlTargetType,

    @Column(name = "target_token")
    val targetToken: String
) : BaseEntity() {

    companion object {
        const val CODE_LENGTH = 8
    }
}
