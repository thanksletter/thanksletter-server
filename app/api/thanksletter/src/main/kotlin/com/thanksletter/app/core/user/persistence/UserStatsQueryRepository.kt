package com.thanksletter.app.core.user.persistence

import com.thanksletter.app.core.user.persistence.dto.UserStatsDto

interface UserStatsQueryRepository {
    fun findByUserSeq(userSeq: Long): UserStatsDto
}
