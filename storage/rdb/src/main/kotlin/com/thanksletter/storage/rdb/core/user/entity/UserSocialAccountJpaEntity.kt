package com.thanksletter.storage.rdb.core.user.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "user_social_account")
class UserSocialAccountJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Column(name = "provider")
    val provider: String,

    @Column(name = "provider_subject")
    val providerSubject: String
) : BaseEntity()
