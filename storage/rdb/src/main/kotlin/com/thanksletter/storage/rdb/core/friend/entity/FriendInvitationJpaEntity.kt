package com.thanksletter.storage.rdb.core.friend.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "friend_invitation")
class FriendInvitationJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "inviter_user_seq")
    val inviterUserSeq: Long,

    @Column(name = "token")
    val token: String
) : BaseEntity() {

    companion object {
        const val TOKEN_LENGTH = 32
    }
}
