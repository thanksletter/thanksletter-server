package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "rolling_paper_anonymous_participant")
class RollingPaperAnonymousParticipantJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "rolling_paper_seq")
    val rollingPaperSeq: Long,

    @Column(name = "anonymous_key_hash")
    val anonymousKeyHash: String
) : BaseEntity()
