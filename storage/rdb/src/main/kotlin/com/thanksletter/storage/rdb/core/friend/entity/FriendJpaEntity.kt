package com.thanksletter.storage.rdb.core.friend.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "friend")
class FriendJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "first_user_seq")
    val firstUserSeq: Long,

    @Column(name = "second_user_seq")
    val secondUserSeq: Long
) : BaseEntity() {

    fun restore() {
        this._deleted = false
    }

    fun delete() {
        this._deleted = true
    }
}
