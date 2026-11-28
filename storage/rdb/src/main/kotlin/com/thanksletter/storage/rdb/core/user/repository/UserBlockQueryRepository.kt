package com.thanksletter.storage.rdb.core.user.repository

interface UserBlockQueryRepository {
    fun existsActiveByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long
    ): Boolean
}
