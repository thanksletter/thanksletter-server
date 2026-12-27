package com.thanksletter.admin.common

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.redis.testcontainers.RedisContainer
import com.thanksletter.admin.core.user.presentation.LoginCommandApi.Companion.LOGIN_STATE_COOKIE_NAME
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.dto.query.KakaoUserDto
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import io.mockk.every
import jakarta.servlet.http.Cookie
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.redis.connection.RedisConnection
import org.springframework.data.redis.core.RedisCallback
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.jdbc.core.ConnectionCallback
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.keygen.KeyGenerators
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.get
import org.springframework.web.util.UriComponentsBuilder
import org.testcontainers.utility.DockerImageName

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(profiles = ["test"])
abstract class DatabaseTestBase {

    companion object {
        const val VALID_CODE_PREFIX = "valid:"
        const val UNAVAILABLE_CODE = "unavailable"
        const val REDIRECT_URI_MISMATCH_CODE = "redirect-uri-mismatch"
        const val ALLOWED_ORIGIN = "https://admin.example.com"
        private const val KAKAO_ERROR_STATUS_CODE = 400
        private const val INVALID_AUTHORIZATION_CODE_ERROR_CODE = "KOE320"
        private const val REDIRECT_URI_MISMATCH_ERROR_CODE = "KOE303"
        const val FAKE_GENDER = "female"
        const val FAKE_AGE_RANGE = "20~29"
        const val FAKE_BIRTHDAY = "0101"
        const val FAKE_BIRTHDAY_TYPE = "SOLAR"
        const val NO_NICKNAME_SUBJECT = "no-nickname"
        private const val FAKE_ACCESS_TOKEN_PREFIX = "access-token:"
        private const val REDIS_IMAGE = "redis:7.2-bookworm"
        private const val FAKE_AUTHORIZATION_URL = "https://login.example.com/authorize"
        private const val STATE = "state"
        private const val DATA = "data"
        private const val SECRET_BYTES = 32
        private const val ACCESS_EXPIRED_TIME = 600
        private const val REFRESH_EXPIRED_TIME = 3_600
        private val CREATE_ORDER_TABLE_NAMES = listOf(
            "user",
            "user_social_account"
        )
        private val secureRandom = SecureRandom()
        private val jwtSecretKey = createRandomSecret()
        private val jwtPayloadSecretKey = createRandomSecret()
        private val jwtSalt = createRandomSecret()

        private val redisContainer: RedisContainer = RedisContainer(DockerImageName.parse(REDIS_IMAGE)).apply { start() }

        private var tablesCreated = false
        private var userQueryWarmedUp = false

        @JvmStatic
        @DynamicPropertySource
        fun registerProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.data.redis.url") { redisContainer.redisURI }
            registry.add("encryption.password") { UUID.randomUUID().toString() }
            registry.add("encryption.salt") { KeyGenerators.string().generateKey() }
            registry.add("redisson.address") { redisContainer.redisURI }
            registry.add("redisson.connect-timeout") { "1s" }
            registry.add("redisson.timeout") { "1s" }
            registry.add("spring.jpa.open-in-view") { false }
            registry.add("jwt.secret-key") { jwtSecretKey }
            registry.add("jwt.payload-secret-key") { jwtPayloadSecretKey }
            registry.add("jwt.salt") { jwtSalt }
            registry.add("jwt.access-expired-time") { ACCESS_EXPIRED_TIME }
            registry.add("jwt.refresh-expired-time") { REFRESH_EXPIRED_TIME }
            registry.add("oauth.kakao.client-id") { UUID.randomUUID().toString() }
            registry.add("oauth.kakao.client-secret") { UUID.randomUUID().toString() }
            registry.add("oauth.kakao.redirect-uri") { FAKE_AUTHORIZATION_URL }
            registry.add("oauth.kakao.connect-timeout") { "1s" }
            registry.add("oauth.kakao.read-timeout") { "1s" }
            registry.add("oauth.kakao.max-response-size") { "64KB" }
            registry.add("cors.allowed-origins") { ALLOWED_ORIGIN }
        }

        private fun createRandomSecret(): String {
            val secret = ByteArray(SECRET_BYTES)
            secureRandom.nextBytes(secret)
            return Base64.getEncoder().encodeToString(secret)
        }
    }

    @MockkBean
    protected lateinit var kakaoOAuthClient: KakaoOAuthClient

    @Autowired
    protected lateinit var mockMvc: MockMvc

    @Autowired
    protected lateinit var objectMapper: ObjectMapper

    @Autowired
    protected lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var stringRedisTemplate: StringRedisTemplate

    @Autowired
    private lateinit var userQueryRepository: UserQueryRepository

    @BeforeEach
    fun initialize() {
        createTablesOnce()
        warmUpUserQueryOnce()
        truncateTables()
        flushRedis()
        stubKakaoOAuthClient()
    }

    protected fun requestLogin(subject: String): MvcResult {
        val authorizationResult = requestAuthorization()
        return requestLoginCallback(
            code = "$VALID_CODE_PREFIX$subject",
            state = readState(authorizationResult = authorizationResult),
            stateCookie = readStateCookie(authorizationResult = authorizationResult)
        )
    }

    protected fun requestLoginCallback(
        code: String,
        state: String,
        stateCookie: String?
    ): MvcResult {
        return mockMvc.get("/api/auth/login/callback") {
            param(
                "code",
                code
            )
            param(
                STATE,
                state
            )
            if (stateCookie != null) {
                cookie(
                    Cookie(
                        LOGIN_STATE_COOKIE_NAME,
                        stateCookie
                    )
                )
            }
        }.andReturn()
    }

    protected fun requestAuthorization(): MvcResult {
        return mockMvc.get("/api/auth/login").andReturn()
    }

    protected fun readState(authorizationResult: MvcResult): String {
        val authorizationUrl = readData(result = authorizationResult)["authorizationUrl"].asText()
        val state = UriComponentsBuilder.fromUriString(authorizationUrl).build().queryParams.getFirst(STATE)
        return checkNotNull(value = state) { "로그인 주소에 상태 값이 없습니다." }
    }

    protected fun readStateCookie(authorizationResult: MvcResult): String? {
        val stateCookie = authorizationResult.response.getCookie(LOGIN_STATE_COOKIE_NAME)
        return stateCookie?.value
    }

    protected fun readData(result: MvcResult): JsonNode {
        return readBody(result = result)[DATA]
    }

    protected fun assertErrorResponse(
        result: MvcResult,
        codeAndMessage: CodeAndMessage
    ) {
        val body = readBody(result = result)
        assertAll(
            { assertEquals(codeAndMessage.code, result.response.status) },
            { assertEquals(codeAndMessage.code, body["code"].asInt()) },
            { assertEquals(codeAndMessage.message, body["message"].asText()) }
        )
    }

    protected fun readBody(result: MvcResult): JsonNode {
        return objectMapper.readTree(result.response.getContentAsString(StandardCharsets.UTF_8))
    }

    protected fun countUsers(): Long? {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user",
            Long::class.java
        )
    }

    protected fun countUserSocialAccountsByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): Long? {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user_social_account WHERE provider = ? AND provider_subject = ?",
            Long::class.java,
            provider,
            providerSubject
        )
    }

    protected fun findSocialProfileByProviderSubject(providerSubject: String): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT profile_image_url, email, gender, age_range, birthday, birthday_type FROM user_social_account WHERE provider_subject = ?",
            providerSubject
        )
    }

    protected fun findNicknameByProviderSubject(providerSubject: String): String {
        return jdbcTemplate.queryForObject(
            "SELECT u.nickname FROM user u JOIN user_social_account usa ON usa.user_seq = u.seq WHERE usa.provider_subject = ?",
            String::class.java,
            providerSubject
        )
    }

    protected fun updateNicknameByProviderSubject(
        providerSubject: String,
        nickname: String
    ) {
        jdbcTemplate.update(
            "UPDATE user u JOIN user_social_account usa ON usa.user_seq = u.seq SET u.nickname = ? WHERE usa.provider_subject = ?",
            nickname,
            providerSubject
        )
    }

    protected fun createFakeNickname(subject: String): String {
        return "카카오$subject"
    }

    protected fun deleteAllUsers() {
        jdbcTemplate.update("UPDATE user SET deleted = TRUE")
    }

    private fun createTablesOnce() {
        if (tablesCreated) {
            return
        }
        jdbcTemplate.execute(
            ConnectionCallback { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("SET FOREIGN_KEY_CHECKS = 0")
                    CREATE_ORDER_TABLE_NAMES.forEach { statement.execute("DROP TABLE IF EXISTS $it") }
                    statement.execute("SET FOREIGN_KEY_CHECKS = 1")
                    TableSchema.readCreateTableStatements(tableNames = CREATE_ORDER_TABLE_NAMES).forEach { statement.execute(it) }
                }
            }
        )
        tablesCreated = true
    }

    private fun warmUpUserQueryOnce() {
        if (userQueryWarmedUp) {
            return
        }
        userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = UUID.randomUUID().toString()
        )
        userQueryWarmedUp = true
    }

    private fun truncateTables() {
        jdbcTemplate.execute(
            ConnectionCallback { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("SET FOREIGN_KEY_CHECKS = 0")
                    CREATE_ORDER_TABLE_NAMES.forEach { statement.execute("TRUNCATE TABLE $it") }
                    statement.execute("SET FOREIGN_KEY_CHECKS = 1")
                }
            }
        )
    }

    private fun flushRedis() {
        stringRedisTemplate.execute(
            RedisCallback<Unit> { connection: RedisConnection ->
                connection.serverCommands().flushDb()
                null
            }
        )
    }

    private fun stubKakaoOAuthClient() {
        every { kakaoOAuthClient.createAuthorizationUrl(state = any()) } answers { "$FAKE_AUTHORIZATION_URL?$STATE=${firstArg<String>()}" }
        every { kakaoOAuthClient.findAccessTokenByCode(code = any()) } answers { toFakeAccessToken(code = firstArg()) }
        every { kakaoOAuthClient.findUserByAccessToken(accessToken = any()) } answers { toFakeKakaoUser(accessToken = firstArg()) }
    }

    private fun toFakeAccessToken(code: String): String {
        if (code == UNAVAILABLE_CODE) {
            throw KakaoOAuthException.of(
                message = "가짜 카카오가 응답하지 않았습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        if (code == REDIRECT_URI_MISMATCH_CODE) {
            throw KakaoOAuthException.of(
                message = "가짜 카카오가 등록되지 않은 돌아갈 주소를 거절했습니다.",
                statusCode = KAKAO_ERROR_STATUS_CODE,
                errorCode = REDIRECT_URI_MISMATCH_ERROR_CODE,
                cause = null
            )
        }
        if (!code.startsWith(VALID_CODE_PREFIX)) {
            throw KakaoOAuthException.of(
                message = "가짜 카카오가 인가 코드를 거절했습니다.",
                statusCode = KAKAO_ERROR_STATUS_CODE,
                errorCode = INVALID_AUTHORIZATION_CODE_ERROR_CODE,
                cause = null
            )
        }
        return FAKE_ACCESS_TOKEN_PREFIX + code.removePrefix(VALID_CODE_PREFIX)
    }

    private fun toFakeKakaoUser(accessToken: String): KakaoUserDto {
        val subject = accessToken.removePrefix(FAKE_ACCESS_TOKEN_PREFIX)
        return KakaoUserDto(
            id = subject,
            nickname = if (subject == NO_NICKNAME_SUBJECT) null else createFakeNickname(subject = subject),
            profileImageUrl = "https://image.example.com/$subject.jpg",
            email = "$subject@example.com",
            gender = FAKE_GENDER,
            ageRange = FAKE_AGE_RANGE,
            birthday = FAKE_BIRTHDAY,
            birthdayType = FAKE_BIRTHDAY_TYPE
        )
    }
}
