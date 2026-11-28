package com.thanksletter.app.core.user.application

interface UserQueryUseCase {
    fun existsActiveUserByUserSeq(userSeq: Long): Boolean

    fun findNicknameByUserSeq(userSeq: Long): String?
}
