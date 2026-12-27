package com.thanksletter.app.common

import com.ninjasquad.springmockk.MockkBean
import com.redis.testcontainers.RedisContainer
import com.thanksletter.external.oauth.google.GoogleOAuthClient
import com.thanksletter.external.oauth.google.dto.query.GoogleUserDto
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.dto.query.KakaoUserDto
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.AGREED_TERMS_VERSIONS
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.PREVIOUS_REFRESH_TOKEN_EXPIRES_AT
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createLoginSessionKey
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createUserLoginSessionsKey
import io.mockk.every
import java.security.SecureRandom
import java.sql.Timestamp
import java.time.Duration
import java.time.LocalDateTime
import java.util.Base64
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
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
import org.testcontainers.containers.localstack.LocalStackContainer
import org.testcontainers.containers.localstack.LocalStackContainer.Service.S3
import org.testcontainers.utility.DockerImageName
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.CreateBucketRequest

@SpringBootTest
@ActiveProfiles(profiles = ["test"])
abstract class DatabaseTestBase {

    companion object {
        const val ALLOWED_ORIGIN = "https://thanksletter.example.com"
        const val SHORT_URL_BASE_URL = "https://tl.example"
        const val SHORT_URL_REDIRECT_BASE_URL = "https://client.example"
        private const val REDIS_IMAGE = "redis:7.2-bookworm"
        private const val LOCALSTACK_IMAGE = "localstack/localstack:3.8"
        const val FILE_STORAGE_BUCKET = "thanksletter-test"
        const val VALID_CODE_PREFIX = "valid:"
        const val UNAVAILABLE_CODE = "unavailable"
        const val REDIRECT_URI_MISMATCH_CODE = "redirect-uri-mismatch"
        const val NO_NICKNAME_SUBJECT = "no-nickname"
        const val FAKE_GENDER = "female"
        const val FAKE_AGE_RANGE = "20~29"
        const val FAKE_BIRTHDAY = "0101"
        const val FAKE_BIRTHDAY_TYPE = "SOLAR"
        private const val SOCIAL_ERROR_STATUS_CODE = 400
        private const val INVALID_AUTHORIZATION_CODE_ERROR_CODE = "KOE320"
        private const val REDIRECT_URI_MISMATCH_ERROR_CODE = "KOE303"
        private const val GOOGLE_INVALID_AUTHORIZATION_CODE_ERROR_CODE = "invalid_grant"
        private const val FAKE_ACCESS_TOKEN_PREFIX = "access-token:"
        private const val FAKE_AUTHORIZATION_URL = "https://login.example.com/authorize"
        private const val SECRET_BYTES = 32
        private const val ACCESS_EXPIRED_TIME = 600
        private const val REFRESH_EXPIRED_TIME = 3_600
        private val CREATE_ORDER_TABLE_NAMES = listOf(
            "user",
            "user_social_account",
            "user_terms_agreement",
            "user_block",
            "friend",
            "friend_request",
            "friend_invitation",
            "short_url",
            "rolling_paper",
            "rolling_paper_member",
            "rolling_paper_password_failure",
            "rolling_paper_invitation",
            "rolling_paper_post_it",
            "rolling_paper_post_it_report",
            "note",
            "guest_note",
            "note_draft",
            "note_report",
            "image",
            "image_upload",
            "notification",
            "inquiry"
        )
        private val secureRandom = SecureRandom()
        private val jwtSecretKey = createRandomSecret()
        private val jwtPayloadSecretKey = createRandomSecret()
        private val jwtSalt = createRandomSecret()

        private val redisContainer: RedisContainer = RedisContainer(DockerImageName.parse(REDIS_IMAGE)).apply { start() }

        private val localStackContainer: LocalStackContainer = LocalStackContainer(DockerImageName.parse(LOCALSTACK_IMAGE))
            .withServices(S3)
            .apply { start() }
            .also { createBucket(container = it) }

        private var tablesCreated = false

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
            registry.add("cors.allowed-origins") { ALLOWED_ORIGIN }
            registry.add("short-url.base-url") { SHORT_URL_BASE_URL }
            registry.add("short-url.redirect-base-url") { SHORT_URL_REDIRECT_BASE_URL }
            registry.add("jwt.secret-key") { jwtSecretKey }
            registry.add("jwt.payload-secret-key") { jwtPayloadSecretKey }
            registry.add("jwt.salt") { jwtSalt }
            registry.add("jwt.access-expired-time") { ACCESS_EXPIRED_TIME }
            registry.add("jwt.refresh-expired-time") { REFRESH_EXPIRED_TIME }
            registry.add("oauth.google.client-id") { UUID.randomUUID().toString() }
            registry.add("oauth.google.client-secret") { UUID.randomUUID().toString() }
            registry.add("oauth.google.redirect-uri") { FAKE_AUTHORIZATION_URL }
            registry.add("oauth.google.connect-timeout") { "1s" }
            registry.add("oauth.google.read-timeout") { "1s" }
            registry.add("oauth.google.max-response-size") { "64KB" }
            registry.add("oauth.kakao.client-id") { UUID.randomUUID().toString() }
            registry.add("oauth.kakao.client-secret") { UUID.randomUUID().toString() }
            registry.add("oauth.kakao.redirect-uri") { FAKE_AUTHORIZATION_URL }
            registry.add("oauth.kakao.connect-timeout") { "1s" }
            registry.add("oauth.kakao.read-timeout") { "1s" }
            registry.add("oauth.kakao.max-response-size") { "64KB" }
            registry.add("file-storage.s3.bucket") { FILE_STORAGE_BUCKET }
            registry.add("file-storage.s3.region") { localStackContainer.region }
            registry.add("file-storage.s3.endpoint") { localStackContainer.getEndpointOverride(S3).toString() }
            registry.add("file-storage.s3.path-style-access") { true }
            registry.add("file-storage.s3.access-key") { localStackContainer.accessKey }
            registry.add("file-storage.s3.secret-key") { localStackContainer.secretKey }
            registry.add("file-storage.s3.api-call-timeout") { "5s" }
            registry.add("file-storage.s3.api-call-attempt-timeout") { "2s" }
        }

        fun createTestS3Client(): S3Client {
            return createS3Client(container = localStackContainer)
        }

        private fun createBucket(container: LocalStackContainer) {
            createS3Client(container = container).use {
                it.createBucket(CreateBucketRequest.builder().bucket(FILE_STORAGE_BUCKET).build())
            }
        }

        private fun createS3Client(container: LocalStackContainer): S3Client {
            val credentials = AwsBasicCredentials.create(
                container.accessKey,
                container.secretKey
            )
            return S3Client.builder()
                .region(Region.of(container.region))
                .endpointOverride(container.getEndpointOverride(S3))
                .forcePathStyle(true)
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .build()
        }

        private fun createRandomSecret(): String {
            val secret = ByteArray(SECRET_BYTES)
            secureRandom.nextBytes(secret)
            return Base64.getEncoder().encodeToString(secret)
        }
    }

    @MockkBean
    protected lateinit var googleOAuthClient: GoogleOAuthClient

    @MockkBean
    protected lateinit var kakaoOAuthClient: KakaoOAuthClient

    @Autowired
    protected lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var stringRedisTemplate: StringRedisTemplate

    @BeforeEach
    fun initialize() {
        createTablesOnce()
        truncateTables()
        flushRedis()
        stubGoogleOAuthClient()
        stubKakaoOAuthClient()
    }

    protected fun findRollingPaperPasswordFailureRows(rollingPaperSeq: Long): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList(
            "SELECT * FROM rolling_paper_password_failure WHERE rolling_paper_seq = ? ORDER BY user_seq",
            rollingPaperSeq
        )
    }

    protected fun insertUserSocialAccount(
        userSeq: Long,
        nickname: String
    ) {
        jdbcTemplate.update(
            "INSERT INTO user (seq, nickname) VALUES (?, ?)",
            userSeq,
            nickname
        )
        jdbcTemplate.update(
            "INSERT INTO user_social_account (user_seq, provider, provider_subject) VALUES (?, 'kakao', ?)",
            userSeq,
            "subject-$userSeq"
        )
    }

    protected fun createThanksLetterUser(userSeq: Long): ThanksLetterUser {
        return ThanksLetterUser.of(
            userSeq = userSeq,
            sessionId = "session-$userSeq"
        )
    }

    protected fun deleteLoginSession(
        userSeq: Long,
        sessionId: String
    ) {
        stringRedisTemplate.delete(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            )
        )
    }

    protected fun updateLoginSessionAgreedTermsVersions(
        userSeq: Long,
        sessionId: String,
        agreedTermsVersions: String
    ) {
        stringRedisTemplate.opsForHash<String, String>().put(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            ),
            AGREED_TERMS_VERSIONS,
            agreedTermsVersions
        )
    }

    protected fun findLoginSessionAgreedTermsVersions(
        userSeq: Long,
        sessionId: String
    ): String? {
        return stringRedisTemplate.opsForHash<String, String>().get(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            ),
            AGREED_TERMS_VERSIONS
        )
    }

    protected fun updateLoginSessionExpiration(
        userSeq: Long,
        sessionId: String,
        expiration: Duration
    ) {
        stringRedisTemplate.expire(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            ),
            expiration
        )
    }

    protected fun expirePreviousRefreshToken(
        userSeq: Long,
        sessionId: String
    ) {
        stringRedisTemplate.opsForHash<String, String>().put(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            ),
            PREVIOUS_REFRESH_TOKEN_EXPIRES_AT,
            "0"
        )
    }

    protected fun findLoginSessionExpiration(
        userSeq: Long,
        sessionId: String
    ): Long {
        return stringRedisTemplate.getExpire(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            )
        )
    }

    protected fun findUserLoginSessionIds(userSeq: Long): Set<String> {
        return stringRedisTemplate.opsForSet().members(createUserLoginSessionsKey(userSeq = userSeq)) ?: emptySet()
    }

    protected fun findPostItReportRows(postItId: String): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList(
            "SELECT r.reporter_user_seq, r.status, r.reason_code, r.detail FROM rolling_paper_post_it_report r JOIN rolling_paper_post_it p ON p.seq = r.rolling_paper_post_it_seq WHERE p.id = ?",
            postItId
        )
    }

    protected fun updateGuestNoteCreatedAt(
        guestNoteSeq: Long,
        createdAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE guest_note SET created_at = ? WHERE seq = ?",
            Timestamp.valueOf(createdAt),
            guestNoteSeq
        )
    }

    protected fun findGuestNoteAcceptRow(guestNoteSeq: Long): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT accepted_user_seq, accepted_note_seq, accepted_at FROM guest_note WHERE seq = ?",
            guestNoteSeq
        )
    }

    protected fun updateShortUrlDeleted() {
        jdbcTemplate.update("UPDATE short_url SET deleted = TRUE")
    }

    protected fun findUserRow(userSeq: Long): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT nickname, status_message, deleted FROM user WHERE seq = ?",
            userSeq
        )
    }

    protected fun deleteUserTermsAgreements(userSeq: Long) {
        jdbcTemplate.update(
            "DELETE FROM user_terms_agreement WHERE user_seq = ?",
            userSeq
        )
    }

    protected fun createFakeNickname(subject: String): String {
        return "카카오$subject"
    }

    protected fun findNoteSenderDeletedAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT sender_deleted_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    protected fun findNoteRecipientDeletedAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT recipient_deleted_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    protected fun findNoteLastModifiedAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT last_modified_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    // TODO: 신고 조회 헬퍼를 QueryDsl로 작성해 보기 (#75 리뷰 학습 포인트)
    protected fun findNoteReportRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT note_seq, reporter_user_seq, status, reason_code, detail FROM note_report ORDER BY seq")
    }

    protected fun findNoteReportedAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT reported_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    protected fun insertImageUpload(
        userSeq: Long,
        fileId: String,
        createdAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "INSERT INTO image_upload (user_seq, file_id, object_key, content_type, file_size, created_at) VALUES (?, ?, ?, 'image/png', 10, ?)",
            userSeq,
            fileId,
            "notes/$fileId.png",
            Timestamp.valueOf(createdAt)
        )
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
                    TableSchema.readCreateTableStatements(tableNames = CREATE_ORDER_TABLE_NAMES).forEach { statement.execute(it) }
                    statement.execute("SET FOREIGN_KEY_CHECKS = 1")
                }
            }
        )
        tablesCreated = true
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

    private fun stubGoogleOAuthClient() {
        every { googleOAuthClient.createAuthorizationUrl(state = any()) } answers { "$FAKE_AUTHORIZATION_URL?state=${firstArg<String>()}" }
        every { googleOAuthClient.findAccessTokenByCode(code = any()) } answers { toFakeGoogleAccessToken(code = firstArg()) }
        every { googleOAuthClient.findUserByAccessToken(accessToken = any()) } answers { toFakeGoogleUser(accessToken = firstArg()) }
    }

    private fun toFakeGoogleAccessToken(code: String): String {
        if (code == UNAVAILABLE_CODE) {
            throw GoogleOAuthException.of(
                message = "가짜 구글이 응답하지 않았습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        if (!code.startsWith(VALID_CODE_PREFIX)) {
            throw GoogleOAuthException.of(
                message = "가짜 구글이 인가 코드를 거절했습니다.",
                statusCode = SOCIAL_ERROR_STATUS_CODE,
                errorCode = GOOGLE_INVALID_AUTHORIZATION_CODE_ERROR_CODE,
                cause = null
            )
        }
        return FAKE_ACCESS_TOKEN_PREFIX + code.removePrefix(VALID_CODE_PREFIX)
    }

    private fun toFakeGoogleUser(accessToken: String): GoogleUserDto {
        val subject = accessToken.removePrefix(FAKE_ACCESS_TOKEN_PREFIX)
        return GoogleUserDto(
            id = subject,
            nickname = "구글$subject",
            profileImageUrl = "https://image.example.com/google/$subject.jpg"
        )
    }

    private fun stubKakaoOAuthClient() {
        every { kakaoOAuthClient.createAuthorizationUrl(state = any()) } answers { "$FAKE_AUTHORIZATION_URL?state=${firstArg<String>()}" }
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
                statusCode = SOCIAL_ERROR_STATUS_CODE,
                errorCode = REDIRECT_URI_MISMATCH_ERROR_CODE,
                cause = null
            )
        }
        if (!code.startsWith(VALID_CODE_PREFIX)) {
            throw KakaoOAuthException.of(
                message = "가짜 카카오가 인가 코드를 거절했습니다.",
                statusCode = SOCIAL_ERROR_STATUS_CODE,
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
