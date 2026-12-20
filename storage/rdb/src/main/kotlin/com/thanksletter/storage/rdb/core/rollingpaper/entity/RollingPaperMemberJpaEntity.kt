package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "rolling_paper_member")
class RollingPaperMemberJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "rolling_paper_seq")
    val rollingPaperSeq: Long,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Column(name = "removed_by_owner")
    private var _removedByOwner: Boolean = false
) : BaseEntity() {

    val removedByOwner: Boolean
        get() = _removedByOwner

    fun leave() {
        this._deleted = true
        this._removedByOwner = false
    }

    fun removeByOwner() {
        this._deleted = true
        this._removedByOwner = true
    }

    fun rejoin() {
        this._deleted = false
        this._removedByOwner = false
    }
}
