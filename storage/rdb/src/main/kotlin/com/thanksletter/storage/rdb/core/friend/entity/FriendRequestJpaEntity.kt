package com.thanksletter.storage.rdb.core.friend.entity

import com.thanksletter.domain.friend.FriendRequestStatus
import com.thanksletter.domain.friend.FriendRequestStatus.ACCEPTED
import com.thanksletter.domain.friend.FriendRequestStatus.DECLINED
import com.thanksletter.domain.friend.FriendRequestStatus.PENDING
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
@Table(name = "friend_request")
class FriendRequestJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "requester_user_seq")
    val requesterUserSeq: Long,

    @Column(name = "receiver_user_seq")
    val receiverUserSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private var _status: FriendRequestStatus = PENDING
) : BaseEntity() {

    val status: FriendRequestStatus
        get() = _status

    fun isPending(): Boolean {
        return _status == PENDING
    }

    fun accept() {
        this._status = ACCEPTED
    }

    fun isReceivedBy(userSeq: Long): Boolean {
        return receiverUserSeq == userSeq
    }

    fun decline() {
        this._status = DECLINED
    }

    fun isAccepted(): Boolean {
        return _status == ACCEPTED
    }

    fun resend() {
        this._status = PENDING
    }
}
