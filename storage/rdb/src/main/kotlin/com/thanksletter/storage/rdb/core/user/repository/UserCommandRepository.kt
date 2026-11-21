package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity

interface UserCommandRepository {
    fun save(user: UserJpaEntity): UserJpaEntity
}
