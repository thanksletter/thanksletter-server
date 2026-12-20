package com.thanksletter.storage.rdb.core.note.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime
import org.hibernate.annotations.DynamicUpdate

@Entity
@DynamicUpdate
@Table(name = "note")
class NoteJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "sender_user_seq")
    val senderUserSeq: Long,

    @Column(name = "recipient_user_seq")
    val recipientUserSeq: Long,

    @Column(name = "content")
    val content: String,

    @Column(name = "signature")
    val signature: String,

    @Column(name = "draft_id")
    val draftId: String? = null,

    @Column(name = "read_at")
    private var _readAt: LocalDateTime? = null,

    @Column(name = "recipient_trashed_at")
    private var _recipientTrashedAt: LocalDateTime? = null,

    @Column(name = "recipient_deleted_at")
    private var _recipientDeletedAt: LocalDateTime? = null,

    @Column(name = "sender_trashed_at")
    private var _senderTrashedAt: LocalDateTime? = null,

    @Column(name = "sender_deleted_at")
    private var _senderDeletedAt: LocalDateTime? = null,

    @Column(name = "reported_at")
    private var _reportedAt: LocalDateTime? = null
) : BaseEntity() {

    companion object {
        const val CONTENT_MAX_LENGTH = 1_000
        const val SIGNATURE_MAX_LENGTH = 10
    }

    val readAt: LocalDateTime?
        get() = _readAt

    val reportedAt: LocalDateTime?
        get() = _reportedAt

    fun isReportedBy(userSeq: Long): Boolean {
        return recipientUserSeq == userSeq && _reportedAt != null
    }

    fun report(reportedAt: LocalDateTime) {
        this._reportedAt = reportedAt
    }
}
