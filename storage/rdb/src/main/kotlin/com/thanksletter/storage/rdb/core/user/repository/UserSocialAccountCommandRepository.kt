package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity

interface UserSocialAccountCommandRepository {
    fun save(userSocialAccount: UserSocialAccountJpaEntity)

    fun deleteAllByUserSeq(userSeq: Long)
}
