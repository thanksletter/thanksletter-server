package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.persistence.dto.UserBlockSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface UserBlockQueryUseCase {
    fun findUserBlockSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<UserBlockSummaryDto>
}
