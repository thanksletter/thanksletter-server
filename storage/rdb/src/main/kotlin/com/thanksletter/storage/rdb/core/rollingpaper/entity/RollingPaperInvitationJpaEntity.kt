package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.ACCEPTED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.CANCELED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.DECLINED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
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
@Table(name = "rolling_paper_invitation")
class RollingPaperInvitationJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "rolling_paper_seq")
    val rollingPaperSeq: Long,

    @Column(name = "inviter_user_seq")
    private var _inviterUserSeq: Long,

    @Column(name = "invitee_user_seq")
    val inviteeUserSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private var _status: RollingPaperInvitationStatus = PENDING
) : BaseEntity() {

    val inviterUserSeq: Long
        get() = _inviterUserSeq

    val status: RollingPaperInvitationStatus
        get() = _status

    fun isPending(): Boolean {
        return _status == PENDING
    }

    fun reinvite(inviterUserSeq: Long) {
        this._inviterUserSeq = inviterUserSeq
        this._status = PENDING
    }

    fun isInvitee(userSeq: Long): Boolean {
        return inviteeUserSeq == userSeq
    }

    fun accept() {
        this._status = ACCEPTED
    }

    fun decline() {
        this._status = DECLINED
    }

    fun isInviter(userSeq: Long): Boolean {
        return _inviterUserSeq == userSeq
    }

    fun cancel() {
        this._status = CANCELED
    }
}
