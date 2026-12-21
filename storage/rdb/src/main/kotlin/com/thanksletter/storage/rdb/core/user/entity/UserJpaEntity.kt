package com.thanksletter.storage.rdb.core.user.entity

import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.domain.notification.NotificationType.FRIEND_REQUEST_RECEIVED
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.domain.notification.NotificationType.POST_IT_RECEIVED
import com.thanksletter.domain.notification.NotificationType.ROLLING_PAPER_INVITED
import com.thanksletter.domain.user.PaperGuide
import com.thanksletter.domain.user.PaperGuide.COACH
import com.thanksletter.domain.user.PaperGuide.WELCOME
import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime
import org.hibernate.annotations.DynamicUpdate

@Entity
@DynamicUpdate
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
    private var _invitationAutoFriend: Boolean = true,

    @Column(name = "note_notification")
    private var _noteNotification: Boolean = true,

    @Column(name = "friend_request_notification")
    private var _friendRequestNotification: Boolean = true,

    @Column(name = "post_it_notification")
    private var _postItNotification: Boolean = true,

    @Column(name = "status_message")
    private var _statusMessage: String? = null,

    @Column(name = "paper_welcome_seen")
    private var _paperWelcomeSeen: Boolean = false,

    @Column(name = "paper_coach_seen")
    private var _paperCoachSeen: Boolean = false
) : BaseEntity() {

    companion object {
        const val NICKNAME_MAX_LENGTH = 10
        const val STATUS_MESSAGE_MAX_LENGTH = 30
        const val WITHDRAWN_USER_NICKNAME = "탈퇴한 사용자"
    }

    val nickname: String
        get() = _nickname

    val friendListPublic: Boolean
        get() = _friendListPublic

    val invitationAutoFriend: Boolean
        get() = _invitationAutoFriend

    val noteNotification: Boolean
        get() = _noteNotification

    val friendRequestNotification: Boolean
        get() = _friendRequestNotification

    val postItNotification: Boolean
        get() = _postItNotification

    val statusMessage: String?
        get() = _statusMessage

    val paperWelcomeSeen: Boolean
        get() = _paperWelcomeSeen

    val paperCoachSeen: Boolean
        get() = _paperCoachSeen

    val createdAt: LocalDateTime?
        get() = _createdAt

    val phoneVerified: Boolean
        get() = _phoneNumber != null

    fun isNotificationEnabled(type: NotificationType): Boolean {
        return when (type) {
            NOTE_RECEIVED -> _noteNotification
            FRIEND_REQUEST_RECEIVED -> _friendRequestNotification
            POST_IT_RECEIVED -> _postItNotification
            FRIEND_ADDED, ROLLING_PAPER_INVITED -> true
        }
    }

    fun updateNotificationEnabled(
        type: NotificationType,
        enabled: Boolean
    ) {
        when (type) {
            NOTE_RECEIVED -> this._noteNotification = enabled
            FRIEND_REQUEST_RECEIVED -> this._friendRequestNotification = enabled
            POST_IT_RECEIVED -> this._postItNotification = enabled
            FRIEND_ADDED, ROLLING_PAPER_INVITED -> Unit
        }
    }

    fun markPaperGuideSeen(guide: PaperGuide) {
        when (guide) {
            WELCOME -> this._paperWelcomeSeen = true
            COACH -> this._paperCoachSeen = true
        }
    }

    fun updateNickname(nickname: String) {
        this._nickname = nickname
    }

    fun updateStatusMessage(statusMessage: String?) {
        this._statusMessage = statusMessage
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
        this._statusMessage = null
    }
}
