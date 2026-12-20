package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.app.core.user.presentation.response.UserProfileResponse
import com.thanksletter.app.core.user.presentation.response.UserStatsResponse
import com.thanksletter.app.core.user.presentation.response.UserSummaryResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/users"])
class UserQueryApi(
    private val userQueryService: UserQueryUseCase,
    private val userProfileImageFacade: UserProfileImageFacade
) {

    @GetMapping(path = ["/me"])
    fun findUserProfile(@LoginOnly(termsAgreementRequired = false) thanksLetterUser: ThanksLetterUser): ApiResponse<UserProfileResponse> {
        val userProfile = userProfileImageFacade.findUserProfile(tlUser = thanksLetterUser)
        val payload = UserProfileResponse.from(userProfile = userProfile)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/me/stats"])
    fun findUserStats(@LoginOnly thanksLetterUser: ThanksLetterUser): ApiResponse<UserStatsResponse> {
        val userStats = userQueryService.findUserStats(tlUser = thanksLetterUser)
        val payload = UserStatsResponse.from(userStats = userStats)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/uids/{uid}"])
    fun findUserByUid(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "uid") uid: String
    ): ApiResponse<UserSummaryResponse> {
        val user = userQueryService.findUserByUid(
            tlUser = thanksLetterUser,
            uid = uid
        )
        val payload = UserSummaryResponse.from(user = user)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
