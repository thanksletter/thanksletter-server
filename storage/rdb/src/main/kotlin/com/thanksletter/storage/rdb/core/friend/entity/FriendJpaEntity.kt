package com.thanksletter.storage.rdb.core.friend.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.MICROS

@Entity
@Table(name = "friend")
class FriendJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "source_seq")
    val source: Long,

    @Column(name = "target_seq")
    val target: Long,

    @Column(name = "memo")
    private var _memo: String? = null,

    @Column(name = "deleted_at")
    private var _deletedAt: LocalDateTime? = null
) : BaseEntity() {

    companion object {
        const val MEMO_MAX_LENGTH = 30
        val RE_REQUEST_WAITING_DURATION: Duration = Duration.ofMinutes(30)
    }

    val memo: String?
        get() = _memo

    val deletedAt: LocalDateTime?
        get() = _deletedAt

    fun isReRequestableAt(requestedAt: Instant): Boolean {
        val deletedAt = _deletedAt ?: return true
        val reRequestableAt = deletedAt.toInstant(UTC).plus(RE_REQUEST_WAITING_DURATION)
        return !requestedAt.truncatedTo(MICROS).isBefore(reRequestableAt)
    }

    fun updateMemo(memo: String) {
        this._memo = memo
    }

    fun deleteMemo() {
        this._memo = null
    }

    fun restore() {
        if (_deleted) {
            this._memo = null
        }
        this._deleted = false
        this._deletedAt = null
    }

    fun delete(deletedAt: Instant) {
        this._deleted = true
        this._memo = null
        this._deletedAt = LocalDateTime.ofInstant(deletedAt.truncatedTo(MICROS), UTC)
    }
}
