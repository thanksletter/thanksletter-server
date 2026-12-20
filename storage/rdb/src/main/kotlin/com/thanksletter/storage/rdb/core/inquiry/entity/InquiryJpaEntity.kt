package com.thanksletter.storage.rdb.core.inquiry.entity

import com.thanksletter.domain.inquiry.InquiryType
import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "inquiry")
class InquiryJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "inquiry_type")
    val inquiryType: InquiryType,

    @Column(name = "title")
    val title: String,

    @Column(name = "content")
    val content: String,

    @Column(name = "answer_content")
    private var _answerContent: String? = null,

    @Column(name = "answered_at")
    private var _answeredAt: LocalDateTime? = null
) : BaseEntity() {

    companion object {
        const val TITLE_MAX_LENGTH = 50
        const val CONTENT_MAX_LENGTH = 1_000
    }

    val answerContent: String?
        get() = _answerContent

    val answeredAt: LocalDateTime?
        get() = _answeredAt

    val createdAt: LocalDateTime?
        get() = _createdAt
}
