package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_AGREED_TERMS_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.UserTermsAgreementFacade
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.memory.core.lock.LockCommandRepository
import java.time.Duration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 약관 동의와 가입 취소 통합 테스트")
internal class UserTermsAgreementFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val CONCURRENT_AGREEMENT_COUNT = 3
        private const val ROLLING_PAPER_CREATE_LOCK_KEY = "rolling-paper-create:$USER_SEQ"
        private const val LOCK_TOKEN = "other-request"
        private val LOCK_EXPIRATION: Duration = Duration.ofSeconds(30)
        private val ALL_TERMS_AGREEMENT_COMMAND = UserTermsAgreementCreateCommand(termsCodes = setOf(SERVICE, PRIVACY))
    }

    @Autowired
    private lateinit var userTermsAgreementFacade: UserTermsAgreementFacade

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var lockCommandRepository: LockCommandRepository

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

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

        val agreements = findUserTermsAgreementRows(userSeq = USER_SEQ)
        assertAll(
            { assertEquals(2, agreements.size) },
            { assertEquals(PRIVACY.name, agreements[0]["terms_code"]) },
            { assertEquals(PRIVACY.version, agreements[0]["terms_version"]) },
            { assertEquals(SERVICE.name, agreements[1]["terms_code"]) },
            { assertEquals(SERVICE.version, agreements[1]["terms_version"]) }
        )
    }

    @Test
    @DisplayName(value = "약관에 동의하면 나에게 받기 롤링 페이퍼를 생성한다.")
    fun termsAgreementPersonalRollingPaperCreationTest() {
        userTermsAgreementFacade.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        val personalRollingPapers = findPersonalRollingPaperRows(userSeq = USER_SEQ)
        assertAll(
            { assertEquals(1, personalRollingPapers.size) },
            { assertEquals("내 롤링 페이퍼", personalRollingPapers.first()["title"]) },
            { assertEquals("SKY", personalRollingPapers.first()["background_color"]) },
            { assertEquals("DOTS", personalRollingPapers.first()["background_pattern"]) }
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

        assertEquals(2, findUserTermsAgreementRows(userSeq = USER_SEQ).size)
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

        assertEquals(1, findPersonalRollingPaperRows(userSeq = USER_SEQ).size)
    }

    @Test
    @DisplayName(value = "현재 버전이 아닌 개인정보 수집·이용 동의 기록만 있으면 현재 버전 동의 기록을 추가한다.")
    fun oldVersionTermsAgreementCurrentVersionSavingTest() {
        insertUserTermsAgreement(
            userSeq = USER_SEQ,
            termsCode = PRIVACY.name,
            termsVersion = "0.9"
        )

        userTermsAgreementFacade.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = ALL_TERMS_AGREEMENT_COMMAND
        )

        val privacyVersions = findUserTermsAgreementRows(userSeq = USER_SEQ)
            .filter { agreement -> agreement["terms_code"] == PRIVACY.name }
            .map { agreement -> agreement["terms_version"] }
        assertEquals(listOf("0.9", PRIVACY.version), privacyVersions.sortedBy { version -> version.toString() })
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

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(2, findUserTermsAgreementRows(userSeq = USER_SEQ).size) },
            { assertEquals(1, findPersonalRollingPaperRows(userSeq = USER_SEQ).size) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 약관에 동의하면 UserNotFoundException이 발생한다.")
    fun withdrawnUserTermsAgreementRejectionTest() {
        updateUserDeleted(userSeq = USER_SEQ)

        val exception = assertThrows<UserTypeException> {
            userTermsAgreementFacade.agreeTerms(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = ALL_TERMS_AGREEMENT_COMMAND
            )
        }

        assertAll(
            { assertEquals(USER_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(findUserTermsAgreementRows(userSeq = USER_SEQ).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자가 가입을 취소하면 사용자와 카카오 계정 연결을 삭제한다.")
    fun signUpCancelUserDeletionTest() {
        userTermsAgreementFacade.cancelSignUp(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(0L, countUsersByUserSeq(userSeq = USER_SEQ)) },
            { assertEquals(0L, countUserSocialAccountsByUserSeq(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "가입을 취소해도 다른 사용자와 카카오 계정 연결은 유지된다.")
    fun signUpCancelOtherUserKeepTest() {
        userTermsAgreementFacade.cancelSignUp(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(1L, countUsersByUserSeq(userSeq = OTHER_USER_SEQ)) },
            { assertEquals(1L, countUserSocialAccountsByUserSeq(userSeq = OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "가입을 취소하면 그 사용자의 모든 로그인 세션이 삭제된다.")
    fun signUpCancelLoginSessionDeletionTest() {
        val token = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))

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
            { assertEquals(1L, countUsersByUserSeq(userSeq = USER_SEQ)) },
            { assertEquals(1L, countUserSocialAccountsByUserSeq(userSeq = USER_SEQ)) }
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
        val token = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))

        assertThrows<UserTypeException> { userTermsAgreementFacade.cancelSignUp(tlUser = tlUser) }

        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        assertEquals(USER_SEQ, loginUser.userSeq)
    }

    @Test
    @DisplayName(value = "이미 가입을 취소한 사용자가 다시 가입 취소를 요청해도 오류 없이 남은 로그인 세션을 삭제한다.")
    fun repeatedSignUpCancelLoginSessionDeletionTest() {
        val tlUser = createThanksLetterUser(userSeq = USER_SEQ)
        userTermsAgreementFacade.cancelSignUp(tlUser = tlUser)
        val token = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))

        userTermsAgreementFacade.cancelSignUp(tlUser = tlUser)

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }
        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 롤링 페이퍼를 생성할 수 없으면 약관 동의 기록도 저장하지 않는다.")
    fun personalRollingPaperCreationFailureTest() {
        lockCommandRepository.acquire(
            key = ROLLING_PAPER_CREATE_LOCK_KEY,
            lockToken = LOCK_TOKEN,
            expiration = LOCK_EXPIRATION
        )

        try {
            assertThrows<LockTypeException> {
                userTermsAgreementFacade.agreeTerms(
                    tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                    command = ALL_TERMS_AGREEMENT_COMMAND
                )
            }
        } finally {
            lockCommandRepository.releaseByKeyAndLockToken(
                key = ROLLING_PAPER_CREATE_LOCK_KEY,
                lockToken = LOCK_TOKEN
            )
        }

        assertAll(
            { assertTrue(findUserTermsAgreementRows(userSeq = USER_SEQ).isEmpty()) },
            { assertTrue(findPersonalRollingPaperRows(userSeq = USER_SEQ).isEmpty()) }
        )
    }
}
