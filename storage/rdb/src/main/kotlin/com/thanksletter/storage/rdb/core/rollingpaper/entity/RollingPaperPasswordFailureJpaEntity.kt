package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "rolling_paper_password_failure")
class RollingPaperPasswordFailureJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "rolling_paper_seq")
    val rollingPaperSeq: Long,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Column(name = "failed_attempt_count")
    private var _failedAttemptCount: Int = 0,

    @Column(name = "locked_until")
    private var _lockedUntil: LocalDateTime? = null
) : BaseEntity() {

    val lockedUntil: LocalDateTime?
        get() = _lockedUntil
}
