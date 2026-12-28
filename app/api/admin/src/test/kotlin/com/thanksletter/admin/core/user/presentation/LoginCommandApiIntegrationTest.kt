package com.thanksletter.admin.core.user.presentation

import com.thanksletter.admin.common.ConcurrencyExecutor
import com.thanksletter.admin.common.DatabaseTestBase
import com.thanksletter.admin.common.DatabaseTestBase.Companion.NO_NICKNAME_SUBJECT
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.WITHDRAWN_USER
import com.thanksletter.admin.core.user.presentation.LoginCommandApi.Companion.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS
import org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN
import org.springframework.http.HttpHeaders.ORIGIN
import org.springframework.test.web.servlet.get

@DisplayName(value = "[IntegrationTest] 로그인 통합 테스트")
internal class LoginCommandApiIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SERVICE_UNAVAILABLE_STATUS_CODE = 503
    }

    @Test
    @DisplayName(value = "로그인 주소를 요청하면 상태 값이 담긴 카카오 로그인 주소를 응답한다.")
    fun loginUrlWithStateResponseTest() {
        val result = mockMvc.get("/api/auth/login").andReturn()

        assertAll(
            { assertEquals(OK.code, result.response.status) },
            { assertTrue(readState(authorizationResult = result).isNotBlank()) }
        )
    }

    @Test
    @DisplayName(value = "로그인 주소를 요청하면 상태 값을 HttpOnly 쿠키로 응답한다.")
    fun loginUrlHttpOnlyStateCookieResponseTest() {
        val result = mockMvc.get("/api/auth/login").andReturn()

        val stateCookie = result.response.getCookie(LOGIN_STATE_COOKIE_NAME)
        assertAll(
            { assertEquals(readState(authorizationResult = result), stateCookie?.value) },
            { assertTrue(stateCookie?.isHttpOnly == true) },
            { assertTrue(stateCookie?.secure == true) }
        )
    }

    @Test
    @DisplayName(value = "허용한 주소에서 로그인 주소를 요청하면 쿠키를 포함한 요청을 허용한다고 응답한다.")
    fun loginUrlCorsCredentialsResponseTest() {
        val result = mockMvc.get("/api/auth/login") { header(ORIGIN, ALLOWED_ORIGIN) }.andReturn()

        assertAll(
            { assertEquals(ALLOWED_ORIGIN, result.response.getHeader(ACCESS_CONTROL_ALLOW_ORIGIN)) },
            { assertEquals("true", result.response.getHeader(ACCESS_CONTROL_ALLOW_CREDENTIALS)) }
        )
    }

    @Test
    @DisplayName(value = "처음 로그인하면 사용자와 카카오 계정 연결을 생성한다.")
    fun firstLoginUserCreationTest() {
        requestLogin(subject = "1001")

        assertAll(
            { assertEquals(1L, countUsers()) },
            {
                assertEquals(
                    1L,
                    countUserSocialAccountsByProviderAndProviderSubject(
                        provider = KAKAO.code,
                        providerSubject = "1001"
                    )
                )
            }
        )
    }

    @Test
    @DisplayName(value = "처음 로그인하면 카카오 프로필 정보를 저장한다.")
    fun firstLoginSocialProfileSavingTest() {
        requestLogin(subject = "1001")

        val socialProfile = findSocialProfileByProviderSubject(providerSubject = "1001")
        assertAll(
            { assertEquals("https://image.example.com/1001.jpg", socialProfile["profile_image_url"]) },
            { assertEquals("1001@example.com", socialProfile["email"]) },
            { assertEquals(FAKE_GENDER, socialProfile["gender"]) },
            { assertEquals(FAKE_AGE_RANGE, socialProfile["age_range"]) },
            { assertEquals(FAKE_BIRTHDAY, socialProfile["birthday"]) },
            { assertEquals(FAKE_BIRTHDAY_TYPE, socialProfile["birthday_type"]) }
        )
    }

    @Test
    @DisplayName(value = "처음 로그인하면 카카오 닉네임을 사용자 닉네임으로 저장한다.")
    fun firstLoginNicknameSavingTest() {
        requestLogin(subject = "1001")

        assertEquals(createFakeNickname(subject = "1001"), findNicknameByProviderSubject(providerSubject = "1001"))
    }

    @Test
    @DisplayName(value = "카카오 닉네임이 10자보다 길면 앞 10자를 사용자 닉네임으로 저장한다.")
    fun firstLoginLongNicknameSavingTest() {
        requestLogin(subject = "1234567890")

        assertEquals("카카오1234567", findNicknameByProviderSubject(providerSubject = "1234567890"))
    }

    @Test
    @DisplayName(value = "다시 로그인해도 사용자 닉네임은 카카오 닉네임으로 변경하지 않는다.")
    fun reloginNicknameKeepingTest() {
        requestLogin(subject = "1001")
        updateNicknameByProviderSubject(
            providerSubject = "1001",
            nickname = "변경한 닉네임"
        )

        requestLogin(subject = "1001")

        assertEquals("변경한 닉네임", findNicknameByProviderSubject(providerSubject = "1001"))
    }

    @Test
    @DisplayName(value = "로그인하면 액세스 토큰, 리프레시 토큰과 만료 시간을 응답한다.")
    fun loginTokenResponseTest() {
        val result = requestLogin(subject = "1001")

        val body = readBody(result = result)
        val data = body["data"]
        assertAll(
            { assertEquals(OK.code, result.response.status) },
            { assertEquals(OK.message, body["message"].asText()) },
            { assertTrue(data["accessToken"].asText().isNotBlank()) },
            { assertTrue(data["refreshToken"].asText().isNotBlank()) },
            { assertTrue(0 < data["accessTokenExpiresInSeconds"].asInt()) },
            { assertTrue(0 < data["refreshTokenExpiresInSeconds"].asInt()) }
        )
    }

    @Test
    @DisplayName(value = "로그인하면 상태 값 쿠키를 삭제한다.")
    fun loginStateCookieDeletionTest() {
        val result = requestLogin(subject = "1001")

        assertEquals(0, result.response.getCookie(LOGIN_STATE_COOKIE_NAME)?.maxAge)
    }

    @Test
    @DisplayName(value = "같은 카카오 계정으로 다시 로그인하면 새 사용자를 생성하지 않는다.")
    fun sameAccountReloginNoUserCreationTest() {
        requestLogin(subject = "1001")

        requestLogin(subject = "1001")

        assertEquals(1L, countUsers())
    }

    @Test
    @DisplayName(value = "다른 카카오 계정으로 로그인하면 사용자를 별도로 생성한다.")
    fun otherAccountLoginUserCreationTest() {
        requestLogin(subject = "1001")

        requestLogin(subject = "1002")

        assertEquals(2L, countUsers())
    }

    @Test
    @DisplayName(value = "같은 카카오 계정으로 동시에 처음 로그인하면 모두 로그인하고 사용자는 하나만 생성한다.")
    fun concurrentFirstLoginSingleUserCreationTest() {
        val authorizationResults = List(3) { requestAuthorization() }

        val statuses = ConcurrencyExecutor.run(
            tasks = authorizationResults.map { authorizationResult ->
                {
                    requestLoginCallback(
                        code = "${VALID_CODE_PREFIX}1001",
                        state = readState(authorizationResult = authorizationResult),
                        stateCookie = readStateCookie(authorizationResult = authorizationResult)
                    ).response.status
                }
            }
        ).map { it.getOrThrow() }

        assertAll(
            { assertEquals(List(3) { OK.code }, statuses) },
            { assertEquals(1L, countUsers()) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 다시 로그인하면 탈퇴 계정 오류가 발생한다.")
    fun withdrawnUserLoginRejectionTest() {
        requestLogin(subject = "1001")
        deleteAllUsers()

        val result = requestLogin(subject = "1001")

        assertErrorResponse(
            result = result,
            codeAndMessage = WITHDRAWN_USER
        )
    }

    @Test
    @DisplayName(value = "카카오 닉네임을 제공받지 못하면 닉네임 필요 오류가 발생하고 가입하지 않는다.")
    fun noNicknameLoginRejectionTest() {
        val result = requestLogin(subject = NO_NICKNAME_SUBJECT)

        assertErrorResponse(
            result = result,
            codeAndMessage = SOCIAL_NICKNAME_REQUIRED
        )
    }

    @Test
    @DisplayName(value = "상태 값 쿠키 없이 요청하면 로그인 요청 오류가 발생한다.")
    fun loginWithoutStateCookieRejectionTest() {
        val authorizationResult = requestAuthorization()

        val result = requestLoginCallback(
            code = "${VALID_CODE_PREFIX}1001",
            state = readState(authorizationResult = authorizationResult),
            stateCookie = null
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = INVALID_LOGIN_STATE
        )
    }

    @Test
    @DisplayName(value = "다른 브라우저에서 발급한 상태 값으로 요청하면 로그인 요청 오류가 발생한다.")
    fun otherBrowserStateLoginRejectionTest() {
        val otherBrowserAuthorizationResult = requestAuthorization()
        val authorizationResult = requestAuthorization()

        val result = requestLoginCallback(
            code = "${VALID_CODE_PREFIX}1001",
            state = readState(authorizationResult = otherBrowserAuthorizationResult),
            stateCookie = readStateCookie(authorizationResult = authorizationResult)
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = INVALID_LOGIN_STATE
        )
    }

    @Test
    @DisplayName(value = "발급하지 않은 상태 값으로 요청하면 로그인 요청 오류가 발생한다.")
    fun unknownStateLoginRejectionTest() {
        val result = requestLoginCallback(
            code = "${VALID_CODE_PREFIX}1001",
            state = "unknown-state",
            stateCookie = "unknown-state"
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = INVALID_LOGIN_STATE
        )
    }

    @Test
    @DisplayName(value = "이미 사용한 상태 값으로 다시 요청하면 로그인 요청 오류가 발생한다.")
    fun usedStateLoginRejectionTest() {
        val authorizationResult = requestAuthorization()
        val state = readState(authorizationResult = authorizationResult)
        val stateCookie = readStateCookie(authorizationResult = authorizationResult)
        requestLoginCallback(
            code = "${VALID_CODE_PREFIX}1001",
            state = state,
            stateCookie = stateCookie
        )

        val result = requestLoginCallback(
            code = "${VALID_CODE_PREFIX}1001",
            state = state,
            stateCookie = stateCookie
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = INVALID_LOGIN_STATE
        )
    }

    @Test
    @DisplayName(value = "카카오가 인가 코드를 거절하면 로그인 정보 만료 오류가 발생한다.")
    fun kakaoRejectedCodeLoginFailureTest() {
        val authorizationResult = requestAuthorization()

        val result = requestLoginCallback(
            code = "invalid-code",
            state = readState(authorizationResult = authorizationResult),
            stateCookie = readStateCookie(authorizationResult = authorizationResult)
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = INVALID_SOCIAL_LOGIN_CODE
        )
    }

    @Test
    @DisplayName(value = "카카오가 돌아갈 주소 불일치로 거절하면 간편 로그인 일시 장애 오류가 발생한다.")
    fun kakaoRedirectUriMismatchLoginUnavailableTest() {
        val authorizationResult = requestAuthorization()

        val result = requestLoginCallback(
            code = REDIRECT_URI_MISMATCH_CODE,
            state = readState(authorizationResult = authorizationResult),
            stateCookie = readStateCookie(authorizationResult = authorizationResult)
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = SOCIAL_LOGIN_UNAVAILABLE
        )
    }

    @Test
    @DisplayName(value = "카카오가 응답하지 않으면 간편 로그인 일시 장애 오류가 발생한다.")
    fun kakaoUnavailableLoginFailureTest() {
        val authorizationResult = requestAuthorization()

        val result = requestLoginCallback(
            code = UNAVAILABLE_CODE,
            state = readState(authorizationResult = authorizationResult),
            stateCookie = readStateCookie(authorizationResult = authorizationResult)
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = SOCIAL_LOGIN_UNAVAILABLE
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
        val authorizationResult = requestAuthorization()

        val result = requestLoginCallback(
            code = "${VALID_CODE_PREFIX}1001",
            state = readState(authorizationResult = authorizationResult),
            stateCookie = readStateCookie(authorizationResult = authorizationResult)
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = SOCIAL_LOGIN_UNAVAILABLE
        )
        verify(exactly = 1) { kakaoOAuthClient.findAccessTokenByCode(code = any()) }
        verify(exactly = 2) { kakaoOAuthClient.findUserByAccessToken(accessToken = any()) }
    }

    @Test
    @DisplayName(value = "콜백 요청 값이 없으면 요청 값 오류가 발생한다.")
    fun loginWithoutParametersInvalidRequestTest() {
        val result = mockMvc.get("/api/auth/login/callback").andReturn()

        assertErrorResponse(
            result = result,
            codeAndMessage = BAD_REQUEST
        )
    }

    @Test
    @DisplayName(value = "콜백 요청 값이 비어 있으면 요청 값 오류가 발생한다.")
    fun loginWithBlankParametersInvalidRequestTest() {
        val result = requestLoginCallback(
            code = "",
            state = "",
            stateCookie = null
        )

        assertErrorResponse(
            result = result,
            codeAndMessage = BAD_REQUEST
        )
    }
}
