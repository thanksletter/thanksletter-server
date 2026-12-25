package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_AGREED_TERMS_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.UserTermsAgreementFacade
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.SKY
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import com.thanksletter.storage.rdb.core.user.entity.UserTermsAgreementJpaEntity
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserTermsAgreementCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserTermsAgreementQueryRepository
import java.util.concurrent.CompletableFuture
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 약관 동의와 가입 취소 통합 테스트")
internal class UserTermsAgreementFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val CONCURRENT_AGREEMENT_COUNT = 3
        private const val ROLLING_PAPER_CREATE_LOCK_KEY = "lock:rolling-paper-create:$USER_SEQ"
        private val ALL_TERMS_AGREEMENT_COMMAND = UserTermsAgreementCreateCommand(termsCodes = setOf(SERVICE, PRIVACY))
    }

    @Autowired
    private lateinit var userTermsAgreementFacade: UserTermsAgreementFacade

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var userQueryRepository: UserQueryRepository

    @Autowired
    private lateinit var userSocialAccountQueryRepository: UserSocialAccountQueryRepository

    @Autowired
    private lateinit var userTermsAgreementQueryRepository: UserTermsAgreementQueryRepository

    @Autowired
    private lateinit var userTermsAgreementCommandRepository: UserTermsAgreementCommandRepository

    @Autowired
    private lateinit var rollingPaperQueryRepository: RollingPaperQueryRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var userQueryService: UserQueryUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "윤기"
        )
    }

    @Test
    @DisplayName(value = "약관에 동의하면 서비스 이용약관과 개인정보 수집·이용 동의를 현재 버전으로 저장한다.")
    fun termsAgreementSavingTest() {
        userTermsAgreementFacade.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        val agreements = userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = USER_SEQ).sortedBy { it.termsCode }
        assertAll(
            { assertEquals(2, agreements.size) },
            { assertEquals(PRIVACY.name, agreements[0].termsCode) },
            { assertEquals(PRIVACY.version, agreements[0].termsVersion) },
            { assertEquals(SERVICE.name, agreements[1].termsCode) },
            { assertEquals(SERVICE.version, agreements[1].termsVersion) }
        )
    }

    @Test
    @DisplayName(value = "약관에 동의하면 나에게 받기 롤링 페이퍼를 생성한다.")
    fun termsAgreementPersonalRollingPaperCreationTest() {
        userTermsAgreementFacade.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        val personalRollingPaper = rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = USER_SEQ)
        assertAll(
            { assertEquals("내 롤링 페이퍼", personalRollingPaper?.title) },
            { assertEquals(SKY, personalRollingPaper?.backgroundColor) },
            { assertEquals(DOTS, personalRollingPaper?.backgroundPattern) }
        )
    }

    @Test
    @DisplayName(value = "이미 현재 버전 약관에 동의한 사용자가 다시 동의해도 동의 기록을 추가하지 않는다.")
    fun repeatedTermsAgreementNoDuplicateTest() {
        val tlUser = createThanksLetterUser(userSeq = USER_SEQ)
        userTermsAgreementFacade.agreeTerms(
            tlUser = tlUser,
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        userTermsAgreementFacade.agreeTerms(
            tlUser = tlUser,
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        assertEquals(2, userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = USER_SEQ).size)
    }

    @Test
    @DisplayName(value = "이미 현재 버전 약관에 동의한 사용자가 다시 동의해도 나에게 받기 롤링 페이퍼를 추가로 생성하지 않는다.")
    fun repeatedTermsAgreementPersonalRollingPaperKeepingTest() {
        val tlUser = createThanksLetterUser(userSeq = USER_SEQ)
        userTermsAgreementFacade.agreeTerms(
            tlUser = tlUser,
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        userTermsAgreementFacade.agreeTerms(
            tlUser = tlUser,
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        val userStats = userQueryService.findUserStats(tlUser = tlUser)
        assertEquals(1L, userStats.rollingPaperCount)
    }

    @Test
    @DisplayName(value = "현재 버전이 아닌 개인정보 수집·이용 동의 기록만 있으면 현재 버전 동의 기록을 추가한다.")
    fun oldVersionTermsAgreementCurrentVersionSavingTest() {
        val oldUserTermsAgreement = UserTermsAgreementJpaEntity(
            userSeq = USER_SEQ,
            termsCode = PRIVACY.name,
            termsVersion = "0.9"
        )
        transactionTemplate.executeWithoutResult {
            userTermsAgreementCommandRepository.saveAll(userTermsAgreements = listOf(oldUserTermsAgreement))
        }

        userTermsAgreementFacade.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        val privacyVersions = userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = USER_SEQ)
            .filter { it.termsCode == PRIVACY.name }
            .map { it.termsVersion }
        assertEquals(listOf("0.9", PRIVACY.version), privacyVersions.sorted())
    }

    @Test
    @DisplayName(value = "같은 사용자가 동시에 약관에 동의해도 동의 기록과 나에게 받기 롤링 페이퍼는 하나씩만 생성한다.")
    fun concurrentTermsAgreementSingleCreationTest() {
        val tlUser = createThanksLetterUser(userSeq = USER_SEQ)

        val results = ConcurrencyExecutor.run(
            tasks = List(CONCURRENT_AGREEMENT_COUNT) {
                {
                    userTermsAgreementFacade.agreeTerms(
                        tlUser = tlUser,
                        command = ALL_TERMS_AGREEMENT_COMMAND
                    )
                }
            }
        )

        val userStats = userQueryService.findUserStats(tlUser = tlUser)
        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(2, userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = USER_SEQ).size) },
            { assertEquals(1L, userStats.rollingPaperCount) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 약관에 동의하면 UserNotFoundException이 발생한다.")
    fun withdrawnUserTermsAgreementRejectionTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val exception = assertThrows<UserTypeException> {
            userTermsAgreementFacade.agreeTerms(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = ALL_TERMS_AGREEMENT_COMMAND
            )
        }

        assertAll(
            { assertEquals(USER_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = USER_SEQ).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자가 가입을 취소하면 사용자와 카카오 계정 연결을 삭제한다.")
    fun signUpCancelUserDeletionTest() {
        userTermsAgreementFacade.cancelSignUp(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val withdrawn = userQueryRepository.existsDeletedByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = "subject-$USER_SEQ"
        )
        assertAll(
            { assertFalse(withdrawn) },
            { assertNull(userQueryRepository.findActiveByUserSeq(userSeq = USER_SEQ)) },
            { assertNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "가입을 취소해도 다른 사용자와 카카오 계정 연결은 유지된다.")
    fun signUpCancelOtherUserKeepTest() {
        userTermsAgreementFacade.cancelSignUp(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertNotNull(userQueryRepository.findActiveByUserSeq(userSeq = OTHER_USER_SEQ)) },
            { assertNotNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "가입을 취소하면 그 사용자의 모든 로그인 세션이 삭제된다.")
    fun signUpCancelLoginSessionDeletionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        userTermsAgreementFacade.cancelSignUp(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }
        assertAll(
            { assertEquals(LOGIN_REQUIRED, exception.codeAndMessage) },
            { assertTrue(findUserLoginSessionIds(userSeq = USER_SEQ).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "약관에 동의한 사용자가 가입 취소를 요청하면 AlreadyAgreedTermsUserException이 발생한다.")
    fun agreedUserSignUpCancelRejectionTest() {
        val tlUser = createThanksLetterUser(userSeq = USER_SEQ)
        userTermsAgreementFacade.agreeTerms(
            tlUser = tlUser,
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        val exception = assertThrows<UserTypeException> { userTermsAgreementFacade.cancelSignUp(tlUser = tlUser) }

        assertAll(
            { assertEquals(ALREADY_AGREED_TERMS_USER, exception.codeAndMessage) },
            { assertNotNull(userQueryRepository.findActiveByUserSeq(userSeq = USER_SEQ)) },
            { assertNotNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "약관에 동의한 사용자가 가입 취소를 요청하면 로그인 세션을 유지한다.")
    fun agreedUserSignUpCancelLoginSessionKeepTest() {
        val tlUser = createThanksLetterUser(userSeq = USER_SEQ)
        userTermsAgreementFacade.agreeTerms(
            tlUser = tlUser,
            command = ALL_TERMS_AGREEMENT_COMMAND
        )
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        assertThrows<UserTypeException> { userTermsAgreementFacade.cancelSignUp(tlUser = tlUser) }

        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        assertEquals(USER_SEQ, loginUser.userSeq)
    }

    @Test
    @DisplayName(value = "이미 가입을 취소한 사용자가 다시 가입 취소를 요청해도 오류 없이 남은 로그인 세션을 삭제한다.")
    fun repeatedSignUpCancelLoginSessionDeletionTest() {
        val tlUser = createThanksLetterUser(userSeq = USER_SEQ)
        userTermsAgreementFacade.cancelSignUp(tlUser = tlUser)
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        userTermsAgreementFacade.cancelSignUp(tlUser = tlUser)

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }
        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 롤링 페이퍼를 생성할 수 없으면 약관 동의 기록도 저장하지 않는다.")
    fun personalRollingPaperCreationFailureTest() {
        val lock = redissonClient.getLock(ROLLING_PAPER_CREATE_LOCK_KEY)
        lock.lock()

        val result = try {
            CompletableFuture.supplyAsync {
                runCatching {
                    userTermsAgreementFacade.agreeTerms(
                        tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                        command = ALL_TERMS_AGREEMENT_COMMAND
                    )
                }
            }.get()
        } finally {
            lock.unlock()
        }

        assertAll(
            { assertTrue(result.exceptionOrNull() is LockTypeException) },
            { assertTrue(userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = USER_SEQ).isEmpty()) },
            { assertNull(rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = USER_SEQ)) }
        )
    }
}
