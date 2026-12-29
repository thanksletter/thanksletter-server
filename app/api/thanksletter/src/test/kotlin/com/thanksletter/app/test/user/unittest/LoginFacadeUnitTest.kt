package com.thanksletter.app.test.user.unittest

import com.thanksletter.app.core.user.application.LoginStateCommandUseCase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.LoginCommand
import com.thanksletter.app.core.user.application.dto.command.SocialUserDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.GoogleOAuthManager
import com.thanksletter.app.core.user.facade.KakaoOAuthManager
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.modules.api.log.RequestLogAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.modules.auth.token.ThanksLetterToken
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes

class LoginFacadeUnitTest : DescribeSpec(body = {
    val userSeq = 1L
    val state = "login-state"
    val code = "login-code"
    val socialAccount = SocialAccount(
        provider = KAKAO,
        subject = "1001"
    )
    val socialProfile = SocialProfile(
        nickname = null,
        profileImageUrl = null,
        email = null,
        gender = null,
        ageRange = null,
        birthday = null,
        birthdayType = null
    )
    val socialUser = SocialUserDto(
        socialAccount = socialAccount,
        socialProfile = socialProfile
    )
    val token = ThanksLetterToken(
        accessToken = "access",
        refreshToken = "refresh",
        accessTokenExpiresInSeconds = 60,
        refreshTokenExpiresInSeconds = 120
    )

    describe(name = "카카오 로그인") {
        context(name = "토큰을 발급하는 동안 사용자가 탈퇴하면") {
            it(name = "발급한 로그인 세션을 삭제하고 USER_NOT_FOUND 예외가 발생한다.") {
                val kakaoOAuthManager = mockk<KakaoOAuthManager>()
                val loginStateCommandService = mockk<LoginStateCommandUseCase>()
                val userQueryService = mockk<UserQueryUseCase>()
                val userCommandService = mockk<UserCommandUseCase>()
                val tokenCommandService = mockk<TokenCommandUseCase>()
                val sessionUserSeqs = mutableSetOf<Long>()
                var withdrawn = false
                every { loginStateCommandService.deleteLoginStateByState(state = state) } returns true
                every { kakaoOAuthManager.findSocialUserByCode(code = code) } returns socialUser
                every { userQueryService.findActiveUserSeqBySocialAccount(socialAccount = socialAccount) } returns userSeq
                every { userCommandService.updateSocialProfile(command = any()) } returns Unit
                every { tokenCommandService.issueToken(command = any()) } answers {
                    withdrawn = true
                    sessionUserSeqs.add(userSeq)
                    token
                }
                every { userQueryService.existsActiveUserByUserSeq(userSeq = userSeq) } answers { !withdrawn }
                every { tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = userSeq) } answers {
                    sessionUserSeqs.remove(userSeq)
                    Unit
                }
                val loginFacade = LoginFacade(
                    googleOAuthManager = mockk<GoogleOAuthManager>(),
                    kakaoOAuthManager = kakaoOAuthManager,
                    loginStateCommandService = loginStateCommandService,
                    userQueryService = userQueryService,
                    userCommandService = userCommandService,
                    tokenCommandService = tokenCommandService
                )

                val command = LoginCommand(
                    provider = KAKAO,
                    code = code,
                    state = state,
                    stateCookie = state,
                    requestedAt = Instant.parse("2026-12-20T12:00:00Z")
                )
                val exception = shouldThrow<UserTypeException> {
                    loginFacade.login(command = command)
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe USER_NOT_FOUND
                    sessionUserSeqs shouldBe emptySet()
                }
            }
        }

        context(name = "사용자를 확인한 뒤 카카오 프로필을 저장하지 못하면") {
            it(name = "요청 로그에 사용자 번호를 기록한다.") {
                val kakaoOAuthManager = mockk<KakaoOAuthManager>()
                val loginStateCommandService = mockk<LoginStateCommandUseCase>()
                val userQueryService = mockk<UserQueryUseCase>()
                val userCommandService = mockk<UserCommandUseCase>()
                every { loginStateCommandService.deleteLoginStateByState(state = state) } returns true
                every { kakaoOAuthManager.findSocialUserByCode(code = code) } returns socialUser
                every { userQueryService.findActiveUserSeqBySocialAccount(socialAccount = socialAccount) } returns userSeq
                every { userCommandService.updateSocialProfile(command = any()) } throws IllegalStateException()
                val loginFacade = LoginFacade(
                    googleOAuthManager = mockk<GoogleOAuthManager>(),
                    kakaoOAuthManager = kakaoOAuthManager,
                    loginStateCommandService = loginStateCommandService,
                    userQueryService = userQueryService,
                    userCommandService = userCommandService,
                    tokenCommandService = mockk()
                )
                val command = LoginCommand(
                    provider = KAKAO,
                    code = code,
                    state = state,
                    stateCookie = state,
                    requestedAt = Instant.parse("2026-12-20T12:00:00Z")
                )
                val request = MockHttpServletRequest()
                val requestAttributes = ServletRequestAttributes(request)
                RequestContextHolder.setRequestAttributes(requestAttributes)

                try {
                    shouldThrow<IllegalStateException> { loginFacade.login(command = command) }
                } finally {
                    RequestContextHolder.resetRequestAttributes()
                }

                request.getAttribute(USER_SEQ_ATTRIBUTE) shouldBe userSeq
            }
        }
    }
})
