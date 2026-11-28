package com.thanksletter.app.core.friend.facade

object FriendLockKeyGenerator {

    private const val FRIEND_LOCK_KEY_PREFIX = "friend"

    fun generate(
        userSeq: Long,
        otherUserSeq: Long
    ): String {
        val firstUserSeq = minOf(
            a = userSeq,
            b = otherUserSeq
        )
        val secondUserSeq = maxOf(
            a = userSeq,
            b = otherUserSeq
        )
        return "$FRIEND_LOCK_KEY_PREFIX:$firstUserSeq:$secondUserSeq"
    }
}
