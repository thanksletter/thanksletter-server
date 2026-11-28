package com.thanksletter.app.core.user.application

interface UserQueryUseCase {
    fun existsActiveUserByUserSeq(userSeq: Long): Boolean

    fun existsBlockByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long
    ): Boolean

    fun findNicknameByUserSeq(userSeq: Long): String?
}
