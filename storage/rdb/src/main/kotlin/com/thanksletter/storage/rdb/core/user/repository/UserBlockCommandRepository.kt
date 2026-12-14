package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserBlockJpaEntity

interface UserBlockCommandRepository {
    fun save(userBlock: UserBlockJpaEntity): UserBlockJpaEntity
}
