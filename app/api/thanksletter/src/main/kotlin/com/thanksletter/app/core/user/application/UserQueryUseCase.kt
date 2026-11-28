package com.thanksletter.app.core.user.application

interface UserQueryUseCase {
    fun existsActiveUserByUserSeq(userSeq: Long): Boolean

    fun findFriendListPublicByUserSeq(userSeq: Long): Boolean?

    fun existsBlockBySourceAndTarget(
        source: Long,
        target: Long
    ): Boolean

    fun findNicknameByUserSeq(userSeq: Long): String?
}
