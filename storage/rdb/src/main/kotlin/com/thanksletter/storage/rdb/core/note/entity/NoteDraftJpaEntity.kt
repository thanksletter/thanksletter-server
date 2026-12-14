package com.thanksletter.storage.rdb.core.note.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "note_draft")
class NoteDraftJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "draft_id")
    val draftId: String,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Column(name = "recipient_user_seq")
    val recipientUserSeq: Long?,

    @Column(name = "content")
    val content: String,

    @Column(name = "signature")
    val signature: String?,

    @Column(name = "saved_at")
    val savedAt: LocalDateTime
) : BaseEntity()
