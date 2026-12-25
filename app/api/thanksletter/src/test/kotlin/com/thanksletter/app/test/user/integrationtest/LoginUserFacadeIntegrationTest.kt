package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.REFRESH_TOKEN_COOKIE_NAME
import com.thanksletter.domain.user.TermsCode
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.storage.rdb.core.user.entity.UserTermsAgreementJpaEntity
import com.thanksletter.storage.rdb.core.user.repository.UserTermsAgreementCommandRepository
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.transaction.support.TransactionTemplate

@SpringBootTest(webEnvironment = RANDOM_PORT)
@DisplayName(value = "[IntegrationTest] 약관 동의 사용자 확인 통합 테스트")
internal class LoginUserFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val FRIENDS_PATH = "/api/friends"
        private const val MY_PROFILE_PATH = "/api/users/me"
        private const val TERMS_AGREEMENT_PATH = "/api/users/me/terms-agreements"
        private const val SIGN_UP_PATH = "/api/users/me/signup"
        private const val TERMS_AGREEMENT_BODY = """{"termsCodes":["SERVICE","PRIVACY"]}"""
        private const val OK_STATUS_CODE = 200
        private const val NO_CONTENT_STATUS_CODE = 204
        private const val UNAUTHORIZED_STATUS_CODE = 401
        private const val FORBIDDEN_STATUS_CODE = 403
        private const val OLD_AGREED_TERMS_VERSIONS = "SERVICE:1.0,PRIVACY:0.9"
    }

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var userTermsAgreementCommandRepository: UserTermsAgreementCommandRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    private val httpClient = HttpClient.newHttpClient()

    private lateinit var token: ThanksLetterToken

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        token = tokenCommandService.issueToken(command = command)
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자가 친구 목록을 조회하면 403으로 거절된다.")
    fun termsNotAgreedRequestRejectionTest() {
        assertEquals(FORBIDDEN_STATUS_CODE, request(path = FRIENDS_PATH))
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자도 내 정보를 조회할 수 있다.")
    fun termsNotAgreedProfileFindTest() {
        assertEquals(OK_STATUS_CODE, request(path = MY_PROFILE_PATH))
    }

    @Test
    @DisplayName(value = "거절된 사용자가 약관에 동의하면 같은 액세스 토큰으로 즉시 이용할 수 있다.")
    fun termsAgreementImmediateAccessTest() {
        assertEquals(FORBIDDEN_STATUS_CODE, request(path = FRIENDS_PATH))

        val agreementStatusCode = request(
            path = TERMS_AGREEMENT_PATH,
            method = "POST",
            body = TERMS_AGREEMENT_BODY
        )

        assertEquals(NO_CONTENT_STATUS_CODE, agreementStatusCode)
        assertEquals(OK_STATUS_CODE, request(path = FRIENDS_PATH))
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자도 가입을 취소할 수 있다.")
    fun termsNotAgreedSignUpCancelTest() {
        val statusCode = request(
            path = SIGN_UP_PATH,
            method = "DELETE"
        )

        assertEquals(NO_CONTENT_STATUS_CODE, statusCode)
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자도 토큰을 재발급하고 로그아웃할 수 있다.")
    fun termsNotAgreedTokenReissueAndLogoutTest() {
        val reissueStatusCode = request(
            path = "/api/auth/refresh",
            method = "POST"
        )
        val logoutStatusCode = request(
            path = "/api/auth/logout",
            method = "POST"
        )

        assertEquals(NO_CONTENT_STATUS_CODE, reissueStatusCode)
        assertEquals(NO_CONTENT_STATUS_CODE, logoutStatusCode)
    }

    @Test
    @DisplayName(value = "약관 동의 정보가 없는 기존 로그인 세션도 약관에 동의한 사용자이면 이용할 수 있다.")
    fun existingLoginSessionAccessTest() {
        val command = UserTermsAgreementCreateCommand(termsCodes = TermsCode.entries.toSet())
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        assertEquals(OK_STATUS_CODE, request(path = FRIENDS_PATH))
    }

    @Test
    @DisplayName(value = "약관 동의를 한 번 확인한 로그인 세션은 토큰을 재발급해도 약관 동의 기록을 다시 조회하지 않는다.")
    fun termsAgreedLoginSessionReuseTest() {
        val command = UserTermsAgreementCreateCommand(termsCodes = TermsCode.entries.toSet())
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )
        assertEquals(OK_STATUS_CODE, request(path = FRIENDS_PATH))
        deleteUserTermsAgreements(userSeq = USER_SEQ)

        val reissuedToken = tokenCommandService.reissueToken(refreshToken = token.refreshToken)
        token = reissuedToken

        assertEquals(OK_STATUS_CODE, request(path = FRIENDS_PATH))
    }

    @Test
    @DisplayName(value = "로그인 세션에 이전 버전 약관 동의가 기록돼 있고 현재 버전에 동의하지 않았으면 403으로 거절된다.")
    fun oldVersionLoginSessionRejectionTest() {
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        updateLoginSessionAgreedTermsVersions(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId,
            agreedTermsVersions = OLD_AGREED_TERMS_VERSIONS
        )

        assertEquals(FORBIDDEN_STATUS_CODE, request(path = FRIENDS_PATH))
    }

    @Test
    @DisplayName(value = "로그인 세션에 이전 버전 약관 동의가 기록돼 있어도 현재 버전에 동의했으면 이용할 수 있고 기록을 현재 버전으로 변경한다.")
    fun oldVersionLoginSessionRecheckTest() {
        val loginUser = tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        updateLoginSessionAgreedTermsVersions(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId,
            agreedTermsVersions = OLD_AGREED_TERMS_VERSIONS
        )
        val command = UserTermsAgreementCreateCommand(termsCodes = TermsCode.entries.toSet())
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val statusCode = request(path = FRIENDS_PATH)

        val agreedTermsVersions = findLoginSessionAgreedTermsVersions(
            userSeq = loginUser.userSeq,
            sessionId = loginUser.sessionId
        )
        assertAll(
            { assertEquals(OK_STATUS_CODE, statusCode) },
            { assertEquals(TermsCode.findCurrentVersions(), agreedTermsVersions) }
        )
    }

    @Test
    @DisplayName(value = "이전 버전 약관에만 동의한 사용자는 403으로 거절된다.")
    fun oldVersionTermsAgreedRequestRejectionTest() {
        val userTermsAgreements = listOf(
            UserTermsAgreementJpaEntity(
                userSeq = USER_SEQ,
                termsCode = SERVICE.name,
                termsVersion = SERVICE.version
            ),
            UserTermsAgreementJpaEntity(
                userSeq = USER_SEQ,
                termsCode = PRIVACY.name,
                termsVersion = "0.9"
            )
        )
        transactionTemplate.executeWithoutResult { userTermsAgreementCommandRepository.saveAll(userTermsAgreements = userTermsAgreements) }

        assertEquals(FORBIDDEN_STATUS_CODE, request(path = FRIENDS_PATH))
    }

    @Test
    @DisplayName(value = "로그아웃한 사용자가 친구 목록을 조회하면 401로 거절된다.")
    fun loggedOutRequestRejectionTest() {
        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = token.refreshToken)

        assertEquals(UNAUTHORIZED_STATUS_CODE, request(path = FRIENDS_PATH))
    }

    private fun request(
        path: String,
        method: String = "GET",
        body: String? = null
    ): Int {
        val bodyPublisher = body?.let { BodyPublishers.ofString(it) } ?: BodyPublishers.noBody()
        val request = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
            .header("Cookie", "$ACCESS_TOKEN_COOKIE_NAME=${token.accessToken}; $REFRESH_TOKEN_COOKIE_NAME=${token.refreshToken}")
            .header("Content-Type", "application/json")
            .method(method, bodyPublisher)
            .build()
        return httpClient.send(request, BodyHandlers.discarding()).statusCode()
    }
}
