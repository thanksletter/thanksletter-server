package com.thanksletter.storage.rdb.core.user.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener

@Entity
@Table(name = "user_terms_agreement")
@EntityListeners(AuditingEntityListener::class)
class UserTermsAgreementJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Column(name = "terms_code")
    val termsCode: String,

    @Column(name = "terms_version")
    val termsVersion: String
) {

    @CreatedDate
    @Column(name = "created_at")
    protected var _createdAt: LocalDateTime? = null

    @CreatedBy
    @Column(name = "created_by")
    protected var _createdBy: Long? = null
}
