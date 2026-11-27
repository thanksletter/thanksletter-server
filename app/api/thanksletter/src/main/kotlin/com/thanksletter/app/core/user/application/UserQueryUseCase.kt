package com.thanksletter.app.core.user.application

interface UserQueryUseCase {
    fun findNicknameByUserSeq(userSeq: Long): String?
}
