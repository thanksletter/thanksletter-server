package com.thanksletter.storage.rdb.core.user.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "user")
class UserJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "uid")
    val uid: String,

    @Column(name = "nickname")
    private var _nickname: String,

    @Column(name = "friend_list_public")
    private var _friendListPublic: Boolean = true,

    @Column(name = "phone_number")
    private var _phoneNumber: String? = null,

    @Column(name = "invitation_auto_friend")
    private var _invitationAutoFriend: Boolean = true
) : BaseEntity() {

    companion object {
        const val NICKNAME_MAX_LENGTH = 10
        const val WITHDRAWN_USER_NICKNAME = "탈퇴한 사용자"
    }

    val nickname: String
        get() = _nickname

    val friendListPublic: Boolean
        get() = _friendListPublic

    val invitationAutoFriend: Boolean
        get() = _invitationAutoFriend

    val phoneVerified: Boolean
        get() = _phoneNumber != null

    fun updateNickname(nickname: String) {
        this._nickname = nickname
    }

    fun updateInvitationAutoFriend(invitationAutoFriend: Boolean) {
        this._invitationAutoFriend = invitationAutoFriend
    }

    fun updateFriendListPublic(friendListPublic: Boolean) {
        this._friendListPublic = friendListPublic
    }

    fun withdraw() {
        this._deleted = true
        this._nickname = WITHDRAWN_USER_NICKNAME
        this._phoneNumber = null
    }
}
