package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.UserBlockQueryUseCase
import com.thanksletter.app.core.user.presentation.response.UserBlockSummaryResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.api.response.CursorPagingResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/users/blocks"])
class UserBlockQueryApi(
    private val userBlockQueryService: UserBlockQueryUseCase,
    private val validator: UserClientValidator
) {

    @GetMapping
    fun findUserBlockSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<CursorPagingResponse<UserBlockSummaryResponse>> {
        validator.validateUserBlockSummariesRequest(cursor = cursor)
        val userBlockSummaries = userBlockQueryService.findUserBlockSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = CursorPagingResponse.of(
            items = userBlockSummaries,
            cursor = cursor,
            indexOf = { it.userBlockSeq },
            mapper = { UserBlockSummaryResponse.from(userBlock = it) }
        )
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
