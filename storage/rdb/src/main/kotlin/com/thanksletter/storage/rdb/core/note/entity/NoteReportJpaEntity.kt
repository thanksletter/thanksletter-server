package com.thanksletter.storage.rdb.core.note.entity

import com.thanksletter.domain.note.NoteReportReason
import com.thanksletter.domain.note.NoteReportStatus
import com.thanksletter.domain.note.NoteReportStatus.RECEIVED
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
@Table(name = "note_report")
class NoteReportJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "note_seq")
    val noteSeq: Long,

    @Column(name = "reporter_user_seq")
    val reporterUserSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    val status: NoteReportStatus = RECEIVED,

    @Enumerated(EnumType.STRING)
    @Column(name = "reason_code")
    val reasonCode: NoteReportReason,

    @Column(name = "detail")
    val detail: String?
) : BaseEntity() {

    companion object {
        const val DETAIL_MAX_LENGTH = 500
    }
}
