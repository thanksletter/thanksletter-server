package com.thanksletter.storage.rdb.core.guestnote.entity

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
@Table(name = "guest_note")
class GuestNoteJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "sender_user_seq")
    val senderUserSeq: Long,

    @Column(name = "draft_id")
    val draftId: String? = null,

    @Column(name = "content")
    val content: String,

    @Column(name = "signature")
    val signature: String,

    @Column(name = "password_hash")
    val passwordHash: String,

    @Column(name = "link_token")
    val linkToken: String,

    @Column(name = "expires_at")
    val expiresAt: LocalDateTime,

    @Column(name = "failed_attempt_count")
    private var _failedAttemptCount: Int = 0,

    @Column(name = "locked_until")
    private var _lockedUntil: LocalDateTime? = null,

    @Column(name = "accepted_user_seq")
    private var _acceptedUserSeq: Long? = null,

    @Column(name = "accepted_note_seq")
    private var _acceptedNoteSeq: Long? = null,

    @Column(name = "accepted_at")
    private var _acceptedAt: LocalDateTime? = null
) : BaseEntity() {

    companion object {
        const val CONTENT_MAX_LENGTH = 1_000
        const val SIGNATURE_MAX_LENGTH = 10
        const val LINK_TOKEN_LENGTH = 32
    }

    val failedAttemptCount: Int
        get() = _failedAttemptCount

    val lockedUntil: LocalDateTime?
        get() = _lockedUntil

    val acceptedUserSeq: Long?
        get() = _acceptedUserSeq

    val acceptedNoteSeq: Long?
        get() = _acceptedNoteSeq

    val acceptedAt: LocalDateTime?
        get() = _acceptedAt
}
