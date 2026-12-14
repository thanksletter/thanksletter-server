package com.thanksletter.storage.rdb.core.user.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "user_block")
class UserBlockJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "blocker_user_seq")
    val blockerUserSeq: Long,

    @Column(name = "blocked_user_seq")
    val blockedUserSeq: Long
) : BaseEntity() {

    fun restore() {
        this._deleted = false
    }

    fun delete() {
        this._deleted = true
    }
}
