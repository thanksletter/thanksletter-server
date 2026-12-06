package com.thanksletter.storage.rdb.core.note.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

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
    val signature: String
) : BaseEntity() {

    companion object {
        const val CONTENT_MAX_LENGTH = 1_000
        const val SIGNATURE_MAX_LENGTH = 10
    }
}
