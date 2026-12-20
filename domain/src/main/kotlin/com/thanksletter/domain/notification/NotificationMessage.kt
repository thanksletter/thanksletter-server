package com.thanksletter.domain.notification

import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.domain.notification.NotificationType.FRIEND_REQUEST_RECEIVED
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.domain.notification.NotificationType.POST_IT_RECEIVED
import com.thanksletter.domain.notification.NotificationType.ROLLING_PAPER_INVITED

object NotificationMessage {

    const val MAX_LENGTH = 255
    private const val UNKNOWN_NICKNAME = "알 수 없음"
    private const val ELLIPSIS = "…"

    fun create(
        type: NotificationType,
        actorNickname: String?,
        targetTitle: String? = null
    ): String {
        val nickname = actorNickname?.takeIf { it.isNotBlank() } ?: UNKNOWN_NICKNAME
        val message = when (type) {
            FRIEND_REQUEST_RECEIVED -> "$nickname 님이 친구 요청을 보냈어요."
            FRIEND_ADDED -> "$nickname 님과 친구가 됐어요."
            NOTE_RECEIVED -> "$nickname 님이 쪽지를 보냈어요."
            POST_IT_RECEIVED -> targetTitle?.let { "$nickname 님이 '$it' 롤링 페이퍼에 포스트잇을 붙였어요." }
                ?: "$nickname 님이 롤링 페이퍼에 포스트잇을 붙였어요."
            ROLLING_PAPER_INVITED -> targetTitle?.let { "$nickname 님이 '$it' 롤링 페이퍼에 초대했어요." }
                ?: "$nickname 님이 롤링 페이퍼에 초대했어요."
        }
        if (message.length <= MAX_LENGTH) {
            return message
        }
        return message.take(n = MAX_LENGTH - ELLIPSIS.length) + ELLIPSIS
    }
}
