package com.thanksletter.app.core.friend.facade

object FriendLockKeyGenerator {

    @JvmStatic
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
        return "$firstUserSeq:$secondUserSeq"
    }
}
