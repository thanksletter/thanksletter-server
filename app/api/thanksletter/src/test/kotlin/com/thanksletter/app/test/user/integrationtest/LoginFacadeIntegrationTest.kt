package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.LoginCommand
import com.thanksletter.app.core.user.application.dto.command.LoginResultDto
import com.thanksletter.app.core.user.application.dto.command.UserCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserNicknameUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.facade.UserTermsAgreementFacade
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.GOOGLE
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import io.mockk.every
import io.mockk.verify
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.util.UriComponentsBuilder

@DisplayName(value = "[IntegrationTest] 소셜 로그인 통합 테스트")
internal class LoginFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SERVICE_UNAVAILABLE_STATUS_CODE = 503
        private const val SUBJECT = "1001"
        private const val OTHER_SUBJECT = "1002"
        private const val LONG_NICKNAME_SUBJECT = "1234567890"
        private const val RANDOM_NICKNAME = "배부른토끼_1413"
        private const val FIRST_USER_SEQ = 1L
        private const val CONCURRENT_LOGIN_COUNT = 3
        private val REQUESTED_AT: Instant = Instant.parse("2026-12-20T12:00:00Z")
    }

    @Autowired
    private lateinit var loginFacade: LoginFacade

    @Autowired
    private lateinit var userWithdrawalFacade: UserWithdrawalFacade

    @Autowired
    private lateinit var userTermsAgreementFacade: UserTermsAgreementFacade

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var userQueryService: UserQueryUseCase

    @Autowired
    private lateinit var userQueryRepository: UserQueryRepository

    @Autowired
    private lateinit var userSocialAccountQueryRepository: UserSocialAccountQueryRepository

    @Autowired
    private lateinit var rollingPaperQueryRepository: RollingPaperQueryRepository

    @Test
    @DisplayName(value = "로그인 주소를 생성하면 카카오 로그인 주소에 상태 값이 담긴다.")
    fun authorizationUrlStateTest() {
        val authorization = loginFacade.createAuthorization(
            provider = KAKAO,
            previousState = null
        )

        val state = UriComponentsBuilder.fromUriString(authorization.authorizationUrl).build().queryParams.getFirst("state")
        assertAll(
            { assertTrue(authorization.state.isNotBlank()) },
            { assertEquals(authorization.state, state) }
        )
    }

    @Test
    @DisplayName(value = "처음 로그인하면 사용자와 카카오 계정 연결을 생성한다.")
    fun firstLoginUserCreationTest() {
        val token = login(subject = SUBJECT)

        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertAll(
            { assertNotNull(user) },
            { assertEquals(loginUser.userSeq, user?.seq) }
        )
    }

    @Test
    @DisplayName(value = "처음 로그인하면 카카오 프로필 정보를 저장한다.")
    fun firstLoginSocialProfileSavingTest() {
        login(subject = SUBJECT)

        val userSocialAccount = userSocialAccountQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertAll(
            { assertEquals("https://image.example.com/$SUBJECT.jpg", userSocialAccount?.profileImageUrl) },
            { assertEquals("$SUBJECT@example.com", userSocialAccount?.email) },
            { assertEquals(FAKE_GENDER, userSocialAccount?.gender) },
            { assertEquals(FAKE_AGE_RANGE, userSocialAccount?.ageRange) },
            { assertEquals(FAKE_BIRTHDAY, userSocialAccount?.birthday) },
            { assertEquals(FAKE_BIRTHDAY_TYPE, userSocialAccount?.birthdayType) }
        )
    }

    @Test
    @DisplayName(value = "처음 로그인하면 카카오 닉네임을 사용자 닉네임으로 저장한다.")
    fun firstLoginNicknameSavingTest() {
        login(subject = SUBJECT)

        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertEquals(createFakeNickname(subject = SUBJECT), user?.nickname)
    }

    @Test
    @DisplayName(value = "카카오 닉네임이 10자보다 길면 앞 10자를 사용자 닉네임으로 저장한다.")
    fun firstLoginLongNicknameSavingTest() {
        login(subject = LONG_NICKNAME_SUBJECT)

        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = LONG_NICKNAME_SUBJECT
        )
        assertEquals("카카오1234567", user?.nickname)
    }

    @Test
    @DisplayName(value = "처음 로그인하면 가입 시각으로 시작하는 6자리 UID를 사용자마다 다르게 저장한다.")
    fun firstLoginUidSavingTest() {
        login(subject = SUBJECT)
        login(subject = OTHER_SUBJECT)

        val uids = listOf(SUBJECT, OTHER_SUBJECT).map {
            userQueryRepository.findActiveByProviderAndProviderSubject(
                provider = KAKAO.code,
                providerSubject = it
            )!!.uid
        }
        assertAll(
            { assertEquals(2, uids.toSet().size) },
            { assertTrue(uids.all { uid -> uid.matches(regex = Regex(pattern = "13A[A-Z0-9]{3}")) }) }
        )
    }

    @Test
    @DisplayName(value = "다시 로그인해도 UID는 변경하지 않는다.")
    fun reloginUidKeepingTest() {
        login(subject = SUBJECT)
        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )!!

        login(subject = SUBJECT)

        val reloginUser = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertEquals(user.uid, reloginUser?.uid)
    }

    @Test
    @DisplayName(value = "다시 로그인해도 사용자 닉네임은 카카오 닉네임으로 변경하지 않는다.")
    fun reloginNicknameKeepingTest() {
        val token = login(subject = SUBJECT)
        val command = UserNicknameUpdateCommand(nickname = "변경한 닉네임")
        userCommandService.updateNickname(
            tlUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken),
            command = command
        )

        login(subject = SUBJECT)

        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertEquals("변경한 닉네임", user?.nickname)
    }

    @Test
    @DisplayName(value = "로그인하면 액세스 토큰, 리프레시 토큰과 만료 시간을 발급한다.")
    fun loginTokenIssueTest() {
        val token = login(subject = SUBJECT)

        assertAll(
            { assertTrue(token.accessToken.isNotBlank()) },
            { assertTrue(token.refreshToken.isNotBlank()) },
            { assertTrue(0 < token.accessTokenExpiresInSeconds) },
            { assertTrue(0 < token.refreshTokenExpiresInSeconds) }
        )
    }

    @Test
    @DisplayName(value = "같은 카카오 계정으로 다시 로그인하면 새 사용자를 생성하지 않는다.")
    fun sameAccountReloginNoUserCreationTest() {
        val firstToken = login(subject = SUBJECT)

        val secondToken = login(subject = SUBJECT)

        val firstUser = tokenQueryService.findLoginUserByAccessToken(accessToken = firstToken.accessToken)
        val secondUser = tokenQueryService.findLoginUserByAccessToken(accessToken = secondToken.accessToken)
        assertEquals(firstUser.userSeq, secondUser.userSeq)
    }

    @Test
    @DisplayName(value = "다른 카카오 계정으로 로그인하면 사용자를 별도로 생성한다.")
    fun otherAccountLoginUserCreationTest() {
        val firstToken = login(subject = SUBJECT)

        val secondToken = login(subject = OTHER_SUBJECT)

        val firstUser = tokenQueryService.findLoginUserByAccessToken(accessToken = firstToken.accessToken)
        val secondUser = tokenQueryService.findLoginUserByAccessToken(accessToken = secondToken.accessToken)
        assertNotEquals(firstUser.userSeq, secondUser.userSeq)
    }

    @Test
    @DisplayName(value = "같은 카카오 계정으로 동시에 처음 로그인하면 모두 로그인하고 사용자는 하나만 생성한다.")
    fun concurrentFirstLoginSingleUserCreationTest() {
        val states = List(CONCURRENT_LOGIN_COUNT) {
            loginFacade.createAuthorization(
                provider = KAKAO,
                previousState = null
            ).state
        }

        val results = ConcurrencyExecutor.run(
            tasks = states.map { state ->
                {
                    val command = LoginCommand(
                        provider = KAKAO,
                        code = "$VALID_CODE_PREFIX$SUBJECT",
                        state = state,
                        stateCookie = state,
                        requestedAt = REQUESTED_AT
                    )
                    loginFacade.login(command = command)
                }
            }
        )

        val userSeqs = results.map { tokenQueryService.findLoginUserByAccessToken(accessToken = it.getOrThrow().token.accessToken).userSeq }
        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(setOf(user?.seq), userSeqs.toSet()) }
        )
    }

    @Test
    @DisplayName(value = "처음 로그인해 가입하면 약관 동의 여부가 거짓이다.")
    fun firstLoginTermsNotAgreedTest() {
        val loginResult = loginWithCode(code = "$VALID_CODE_PREFIX$SUBJECT")

        assertFalse(loginResult.termsAgreed)
    }

    @Test
    @DisplayName(value = "약관에 동의한 사용자가 다시 로그인하면 약관 동의 여부가 참이다.")
    fun termsAgreedUserReloginTermsAgreedTest() {
        val token = login(subject = SUBJECT)
        val command = UserTermsAgreementCreateCommand(termsCodes = setOf(SERVICE, PRIVACY))
        userTermsAgreementFacade.agreeTerms(
            tlUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken),
            command = command
        )

        val loginResult = loginWithCode(code = "$VALID_CODE_PREFIX$SUBJECT")

        assertTrue(loginResult.termsAgreed)
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자가 다시 로그인하면 약관 동의 여부가 거짓이다.")
    fun termsNotAgreedUserReloginTermsNotAgreedTest() {
        login(subject = SUBJECT)

        val loginResult = loginWithCode(code = "$VALID_CODE_PREFIX$SUBJECT")

        assertFalse(loginResult.termsAgreed)
    }

    @Test
    @DisplayName(value = "처음 로그인해 가입해도 약관에 동의하기 전에는 나에게 받기 롤링 페이퍼를 생성하지 않는다.")
    fun signUpBeforeTermsAgreementNoPersonalRollingPaperTest() {
        val token = login(subject = SUBJECT)

        val userSeq = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken).userSeq
        assertNull(rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = userSeq))
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 같은 카카오 계정으로 다시 로그인하면 새 사용자로 가입한다.")
    fun withdrawnUserRejoinTest() {
        val token = login(subject = SUBJECT)
        val withdrawnUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        userWithdrawalFacade.withdrawUser(tlUser = withdrawnUser)

        val rejoinedToken = login(subject = SUBJECT)

        val rejoinedUser = tokenQueryService.findLoginUserByAccessToken(accessToken = rejoinedToken.accessToken)
        val withdrawn = userQueryRepository.existsDeletedByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertAll(
            { assertNotEquals(withdrawnUser.userSeq, rejoinedUser.userSeq) },
            { assertTrue(withdrawn) },
            { assertNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = withdrawnUser.userSeq)) },
            { assertNotNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = rejoinedUser.userSeq)) }
        )
    }

    @Test
    @DisplayName(value = "가입을 취소한 사용자가 같은 카카오 계정으로 다시 로그인하면 새 사용자로 가입한다.")
    fun canceledSignUpUserRejoinTest() {
        val token = login(subject = SUBJECT)
        val canceledUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        userTermsAgreementFacade.cancelSignUp(tlUser = canceledUser)

        val rejoinedToken = login(subject = SUBJECT)

        val rejoinedUser = tokenQueryService.findLoginUserByAccessToken(accessToken = rejoinedToken.accessToken)
        val withdrawn = userQueryRepository.existsDeletedByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertAll(
            { assertNotEquals(canceledUser.userSeq, rejoinedUser.userSeq) },
            { assertFalse(withdrawn) },
            { assertFalse(userQueryService.existsActiveUserByUserSeq(userSeq = canceledUser.userSeq)) },
            { assertNotNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = rejoinedUser.userSeq)) }
        )
    }

    @Test
    @DisplayName(value = "카카오 닉네임을 제공받지 못하면 닉네임 필수 오류로 가입을 거절한다.")
    fun noNicknameLoginRejectionTest() {
        val exception = assertThrows(UserTypeException::class.java) {
            login(subject = NO_NICKNAME_SUBJECT)
        }

        assertAll(
            { assertEquals(SOCIAL_NICKNAME_REQUIRED, exception.codeAndMessage) },
            { assertFalse(userQueryService.existsActiveUserByUserSeq(userSeq = FIRST_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "임의 닉네임을 사용하는 사용자가 다시 로그인하면 카카오 닉네임으로 변경한다.")
    fun reloginRandomNicknameReplacingTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = SUBJECT
        )
        val socialProfile = SocialProfile(
            nickname = RANDOM_NICKNAME,
            profileImageUrl = null,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val userCreateCommand = UserCreateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile,
            createdAt = REQUESTED_AT
        )
        userCommandService.createUserIfAbsent(command = userCreateCommand)

        login(subject = SUBJECT)

        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertEquals(createFakeNickname(subject = SUBJECT), user?.nickname)
    }

    @Test
    @DisplayName(value = "닉네임 변경 락을 얻지 못해도 로그인하고 임의 닉네임을 유지한다.")
    fun reloginWhileNicknameLockedTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = SUBJECT
        )
        val socialProfile = SocialProfile(
            nickname = RANDOM_NICKNAME,
            profileImageUrl = null,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val userCreateCommand = UserCreateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile,
            createdAt = REQUESTED_AT
        )
        val userSeq = userCommandService.createUserIfAbsent(command = userCreateCommand)
        val lock = redissonClient.getLock("lock:user:$userSeq")
        val locked = CountDownLatch(1)
        val release = CountDownLatch(1)
        val holder = Thread {
            lock.lock()
            locked.countDown()
            release.await(10, SECONDS)
            lock.unlock()
        }
        holder.start()
        locked.await(5, SECONDS)

        try {
            login(subject = SUBJECT)
        } finally {
            release.countDown()
            holder.join()
        }

        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = SUBJECT
        )
        assertEquals(RANDOM_NICKNAME, user?.nickname)
    }

    @Test
    @DisplayName(value = "임의 닉네임을 사용하는 사용자가 카카오 닉네임 없이 다시 로그인하면 임의 닉네임을 유지한다.")
    fun reloginWithoutNicknameRandomNicknameKeepingTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = NO_NICKNAME_SUBJECT
        )
        val socialProfile = SocialProfile(
            nickname = RANDOM_NICKNAME,
            profileImageUrl = null,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val userCreateCommand = UserCreateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile,
            createdAt = REQUESTED_AT
        )
        userCommandService.createUserIfAbsent(command = userCreateCommand)

        login(subject = NO_NICKNAME_SUBJECT)

        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = NO_NICKNAME_SUBJECT
        )
        assertEquals(RANDOM_NICKNAME, user?.nickname)
    }

    @Test
    @DisplayName(value = "상태 값 쿠키 없이 로그인하면 로그인 요청 오류가 발생한다.")
    fun loginWithoutStateCookieRejectionTest() {
        val state = loginFacade.createAuthorization(
            provider = KAKAO,
            previousState = null
        ).state

        val command = LoginCommand(
            provider = KAKAO,
            code = "$VALID_CODE_PREFIX$SUBJECT",
            state = state,
            stateCookie = null,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows(UserTypeException::class.java) {
            loginFacade.login(command = command)
        }

        assertEquals(INVALID_LOGIN_STATE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "다른 브라우저에서 발급한 상태 값으로 로그인하면 로그인 요청 오류가 발생한다.")
    fun otherBrowserStateLoginRejectionTest() {
        val otherBrowserState = loginFacade.createAuthorization(
            provider = KAKAO,
            previousState = null
        ).state
        val state = loginFacade.createAuthorization(
            provider = KAKAO,
            previousState = null
        ).state

        val command = LoginCommand(
            provider = KAKAO,
            code = "$VALID_CODE_PREFIX$SUBJECT",
            state = otherBrowserState,
            stateCookie = state,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows(UserTypeException::class.java) {
            loginFacade.login(command = command)
        }

        assertEquals(INVALID_LOGIN_STATE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "로그인을 새로 시작하면 이전에 발급한 상태 값으로 로그인할 수 없다.")
    fun previousStateLoginRejectionTest() {
        val previousState = loginFacade.createAuthorization(
            provider = KAKAO,
            previousState = null
        ).state
        loginFacade.createAuthorization(
            provider = GOOGLE,
            previousState = previousState
        )

        val command = LoginCommand(
            provider = KAKAO,
            code = "$VALID_CODE_PREFIX$SUBJECT",
            state = previousState,
            stateCookie = previousState,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows(UserTypeException::class.java) {
            loginFacade.login(command = command)
        }

        assertEquals(INVALID_LOGIN_STATE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "발급하지 않은 상태 값으로 로그인하면 로그인 요청 오류가 발생한다.")
    fun unknownStateLoginRejectionTest() {
        val command = LoginCommand(
            provider = KAKAO,
            code = "$VALID_CODE_PREFIX$SUBJECT",
            state = "unknown-state",
            stateCookie = "unknown-state",
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows(UserTypeException::class.java) {
            loginFacade.login(command = command)
        }

        assertEquals(INVALID_LOGIN_STATE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 사용한 상태 값으로 다시 로그인하면 로그인 요청 오류가 발생한다.")
    fun usedStateLoginRejectionTest() {
        val state = loginFacade.createAuthorization(
            provider = KAKAO,
            previousState = null
        ).state
        val command = LoginCommand(
            provider = KAKAO,
            code = "$VALID_CODE_PREFIX$SUBJECT",
            state = state,
            stateCookie = state,
            requestedAt = REQUESTED_AT
        )
        loginFacade.login(command = command)

        val exception = assertThrows(UserTypeException::class.java) { loginFacade.login(command = command) }

        assertEquals(INVALID_LOGIN_STATE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "카카오가 인가 코드를 거절하면 카카오 로그인 정보 오류가 발생한다.")
    fun kakaoRejectedCodeLoginFailureTest() {
        val exception = assertThrows(UserTypeException::class.java) { loginWithCode(code = "invalid-code") }

        assertEquals(INVALID_SOCIAL_LOGIN_CODE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "카카오가 돌아갈 주소 불일치로 거절하면 카카오 로그인 장애 오류가 발생한다.")
    fun kakaoRedirectUriMismatchLoginUnavailableTest() {
        val exception = assertThrows(UserTypeException::class.java) { loginWithCode(code = REDIRECT_URI_MISMATCH_CODE) }

        assertEquals(SOCIAL_LOGIN_UNAVAILABLE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "카카오가 응답하지 않으면 카카오 로그인 장애 오류가 발생한다.")
    fun kakaoUnavailableLoginFailureTest() {
        val exception = assertThrows(UserTypeException::class.java) { loginWithCode(code = UNAVAILABLE_CODE) }

        assertAll(
            { assertEquals(SOCIAL_LOGIN_UNAVAILABLE, exception.codeAndMessage) },
            { assertFalse(userQueryService.existsActiveUserByUserSeq(userSeq = FIRST_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "카카오 사용자 정보 조회가 계속 실패하면 토큰을 다시 발급하지 않고 조회만 한 번 재시도한다.")
    fun kakaoUserRetryTest() {
        val temporaryFailure = KakaoOAuthException.of(
            message = "가짜 카카오에 일시 장애가 발생했습니다.",
            statusCode = SERVICE_UNAVAILABLE_STATUS_CODE,
            errorCode = null,
            cause = null
        )
        every { kakaoOAuthClient.findUserByAccessToken(accessToken = any()) } throws temporaryFailure

        val exception = assertThrows(UserTypeException::class.java) { login(subject = "1001") }

        assertEquals(SOCIAL_LOGIN_UNAVAILABLE, exception.codeAndMessage)
        verify(exactly = 1) { kakaoOAuthClient.findAccessTokenByCode(code = any()) }
        verify(exactly = 2) { kakaoOAuthClient.findUserByAccessToken(accessToken = any()) }
    }

    @Test
    @DisplayName(value = "구글로 처음 로그인하면 사용자와 구글 계정 연결을 생성한다.")
    fun googleFirstLoginUserCreationTest() {
        val token = loginWithGoogle(code = "$VALID_CODE_PREFIX$SUBJECT").token

        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = GOOGLE.code,
            providerSubject = SUBJECT
        )
        val userSocialAccount = userSocialAccountQueryRepository.findActiveByProviderAndProviderSubject(
            provider = GOOGLE.code,
            providerSubject = SUBJECT
        )
        assertAll(
            { assertEquals(loginUser.userSeq, user?.seq) },
            { assertEquals("구글$SUBJECT", user?.nickname) },
            { assertEquals("https://image.example.com/google/$SUBJECT.jpg", userSocialAccount?.profileImageUrl) },
            { assertNull(userSocialAccount?.email) }
        )
    }

    @Test
    @DisplayName(value = "동일한 구글 계정으로 다시 로그인하면 사용자를 새로 생성하지 않는다.")
    fun googleReloginNoUserCreationTest() {
        val firstToken = loginWithGoogle(code = "$VALID_CODE_PREFIX$SUBJECT").token
        val secondToken = loginWithGoogle(code = "$VALID_CODE_PREFIX$SUBJECT").token

        val firstUser = tokenQueryService.findLoginUserByAccessToken(accessToken = firstToken.accessToken)
        val secondUser = tokenQueryService.findLoginUserByAccessToken(accessToken = secondToken.accessToken)
        assertEquals(firstUser.userSeq, secondUser.userSeq)
    }

    @Test
    @DisplayName(value = "카카오와 구글의 사용자 고유 번호가 동일해도 별도 사용자를 생성한다.")
    fun kakaoAndGoogleSeparateUserCreationTest() {
        val kakaoToken = login(subject = SUBJECT)
        val googleToken = loginWithGoogle(code = "$VALID_CODE_PREFIX$SUBJECT").token

        val kakaoUser = tokenQueryService.findLoginUserByAccessToken(accessToken = kakaoToken.accessToken)
        val googleUser = tokenQueryService.findLoginUserByAccessToken(accessToken = googleToken.accessToken)
        assertNotEquals(kakaoUser.userSeq, googleUser.userSeq)
    }

    @Test
    @DisplayName(value = "구글이 인가 코드를 거절하면 INVALID_SOCIAL_LOGIN_CODE 예외가 발생한다.")
    fun googleRejectedCodeLoginFailureTest() {
        val exception = assertThrows(UserTypeException::class.java) { loginWithGoogle(code = "invalid-code") }

        assertEquals(INVALID_SOCIAL_LOGIN_CODE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "구글이 응답하지 않으면 SOCIAL_LOGIN_UNAVAILABLE 예외가 발생한다.")
    fun googleUnavailableLoginFailureTest() {
        val exception = assertThrows(UserTypeException::class.java) { loginWithGoogle(code = UNAVAILABLE_CODE) }

        assertEquals(SOCIAL_LOGIN_UNAVAILABLE, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "구글 사용자 정보 조회가 일시적으로 실패하면 한 번 재시도한다.")
    fun googleUserRetryTest() {
        val temporaryFailure = GoogleOAuthException.of(
            message = "구글이 오류를 응답했습니다.",
            statusCode = SERVICE_UNAVAILABLE_STATUS_CODE,
            errorCode = null,
            cause = null
        )
        every { googleOAuthClient.findUserByAccessToken(accessToken = any()) } throws temporaryFailure

        assertThrows(UserTypeException::class.java) { loginWithGoogle(code = "$VALID_CODE_PREFIX$SUBJECT") }

        verify(exactly = 1) { googleOAuthClient.findAccessTokenByCode(code = any()) }
        verify(exactly = 2) { googleOAuthClient.findUserByAccessToken(accessToken = any()) }
    }

    private fun login(subject: String): ThanksLetterToken {
        return loginWithCode(code = "$VALID_CODE_PREFIX$subject").token
    }

    private fun loginWithCode(code: String): LoginResultDto {
        val state = loginFacade.createAuthorization(
            provider = KAKAO,
            previousState = null
        ).state
        val command = LoginCommand(
            provider = KAKAO,
            code = code,
            state = state,
            stateCookie = state,
            requestedAt = REQUESTED_AT
        )
        return loginFacade.login(command = command)
    }

    private fun loginWithGoogle(code: String): LoginResultDto {
        val state = loginFacade.createAuthorization(
            provider = GOOGLE,
            previousState = null
        ).state
        val command = LoginCommand(
            provider = GOOGLE,
            code = code,
            state = state,
            stateCookie = state,
            requestedAt = REQUESTED_AT
        )
        return loginFacade.login(command = command)
    }
}
