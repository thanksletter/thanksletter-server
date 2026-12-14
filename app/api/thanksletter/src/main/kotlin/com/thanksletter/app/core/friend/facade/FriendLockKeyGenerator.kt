package com.thanksletter.app.core.friend.facade

object FriendLockKeyGenerator {

    private const val FRIEND_LOCK_KEY_PREFIX = "friend"

    fun generate(
        source: Long,
        target: Long
    ): String {
        val firstUserSeq = minOf(
            a = source,
            b = target
        )
        val secondUserSeq = maxOf(
            a = source,
            b = target
        )
        return "$FRIEND_LOCK_KEY_PREFIX:$firstUserSeq:$secondUserSeq"
    }
}
