package com.thanksletter.storage.rdb.core.note.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.MICROS

@Entity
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

    @Column(name = "read_at")
    private var _readAt: LocalDateTime? = null,

    @Column(name = "recipient_trashed_at")
    private var _recipientTrashedAt: LocalDateTime? = null
) : BaseEntity() {

    companion object {
        const val CONTENT_MAX_LENGTH = 1_000
        const val SIGNATURE_MAX_LENGTH = 10
    }

    val readAt: LocalDateTime?
        get() = _readAt

    val recipientTrashedAt: LocalDateTime?
        get() = _recipientTrashedAt

    fun isReceivedBy(userSeq: Long): Boolean {
        return !deleted && recipientUserSeq == userSeq
    }

    fun moveToTrash(trashedAt: Instant) {
        if (_recipientTrashedAt != null) {
            return
        }
        this._recipientTrashedAt = LocalDateTime.ofInstant(trashedAt.truncatedTo(MICROS), UTC)
    }
}
