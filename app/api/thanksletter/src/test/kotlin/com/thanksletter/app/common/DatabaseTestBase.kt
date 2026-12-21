package com.thanksletter.app.common

import com.ninjasquad.springmockk.MockkBean
import com.redis.testcontainers.RedisContainer
import com.thanksletter.domain.user.TermsCode
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.dto.KakaoUserDto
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
import org.springframework.jdbc.support.GeneratedKeyHolder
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
        private const val SHARE_TOKEN_LENGTH = 32
        private const val ANONYMOUS_KEY_HASH_LENGTH = 64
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
        private const val KAKAO_ERROR_STATUS_CODE = 400
        private const val INVALID_AUTHORIZATION_CODE_ERROR_CODE = "KOE320"
        private const val REDIRECT_URI_MISMATCH_ERROR_CODE = "KOE303"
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
    private lateinit var kakaoOAuthClient: KakaoOAuthClient

    @Autowired
    protected lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var stringRedisTemplate: StringRedisTemplate

    @BeforeEach
    fun initialize() {
        createTablesOnce()
        truncateTables()
        flushRedis()
        stubKakaoOAuthClient()
    }

    protected fun insertRollingPaper(
        rollingPaperId: String,
        userSeq: Long,
        deleted: Boolean
    ): Long {
        jdbcTemplate.update(
            """
            INSERT INTO rolling_paper (id, user_seq, paper_type, title, background_color, background_pattern, share_token, link_status, deleted)
            VALUES (?, ?, 'PERSONAL', '생일', 'CREAM', 'DOTS', ?, 'OPEN', ?)
            """.trimIndent(),
            rollingPaperId,
            userSeq,
            rollingPaperId.padEnd(
                length = SHARE_TOKEN_LENGTH,
                padChar = 'x'
            ),
            deleted
        )
        return jdbcTemplate.queryForObject(
            "SELECT seq FROM rolling_paper WHERE id = ?",
            Long::class.java,
            rollingPaperId
        )
    }

    protected fun insertPostIt(
        postItId: String,
        rollingPaperSeq: Long,
        authorUserSeq: Long?
    ) {
        val anonymousKeyHash = if (authorUserSeq == null) "a".repeat(n = ANONYMOUS_KEY_HASH_LENGTH) else null
        jdbcTemplate.update(
            """
            INSERT INTO rolling_paper_post_it (id, rolling_paper_seq, author_user_seq, anonymous_key_hash, author_name, content, color_code, display_style, text_size, position_x, position_y, width, height, rotation)
            VALUES (?, ?, ?, ?, '지민', '고마워', 'YELLOW', 'NOTE', 'M', 100, 100, 220, 140, 0)
            """.trimIndent(),
            postItId,
            rollingPaperSeq,
            authorUserSeq,
            anonymousKeyHash
        )
    }

    protected fun updatePostItDeletion(
        postItId: String,
        deletedAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE rolling_paper_post_it SET deleted = TRUE, deleted_at = ? WHERE id = ?",
            Timestamp.valueOf(deletedAt),
            postItId
        )
    }

    protected fun updatePostItHidden(postItId: String) {
        jdbcTemplate.update(
            "UPDATE rolling_paper_post_it SET hidden_at = NOW() WHERE id = ?",
            postItId
        )
    }

    protected fun updateRollingPaperTypeToGroup(rollingPaperId: String) {
        jdbcTemplate.update(
            "UPDATE rolling_paper SET paper_type = 'GROUP' WHERE id = ?",
            rollingPaperId
        )
    }

    protected fun updateRollingPaperPasswordHash(
        rollingPaperId: String,
        passwordHash: String
    ) {
        jdbcTemplate.update(
            "UPDATE rolling_paper SET password_hash = ? WHERE id = ?",
            passwordHash,
            rollingPaperId
        )
    }

    protected fun updateRollingPaperLinkClosed(rollingPaperId: String) {
        jdbcTemplate.update(
            "UPDATE rolling_paper SET link_status = 'CLOSED' WHERE id = ?",
            rollingPaperId
        )
    }

    protected fun insertRollingPaperMember(
        rollingPaperSeq: Long,
        userSeq: Long
    ) {
        jdbcTemplate.update(
            "INSERT INTO rolling_paper_member (rolling_paper_seq, user_seq) VALUES (?, ?)",
            rollingPaperSeq,
            userSeq
        )
    }

    protected fun updateRollingPaperMemberDeleted(
        rollingPaperSeq: Long,
        userSeq: Long
    ) {
        jdbcTemplate.update(
            "UPDATE rolling_paper_member SET deleted = TRUE WHERE rolling_paper_seq = ? AND user_seq = ?",
            rollingPaperSeq,
            userSeq
        )
    }

    protected fun updateRollingPaperMemberRemovedByOwner(
        rollingPaperSeq: Long,
        userSeq: Long
    ) {
        jdbcTemplate.update(
            "UPDATE rolling_paper_member SET deleted = TRUE, removed_by_owner = TRUE WHERE rolling_paper_seq = ? AND user_seq = ?",
            rollingPaperSeq,
            userSeq
        )
    }

    protected fun findRollingPaperMemberRemovedByOwner(
        rollingPaperSeq: Long,
        userSeq: Long
    ): Boolean {
        return jdbcTemplate.queryForObject(
            "SELECT removed_by_owner FROM rolling_paper_member WHERE rolling_paper_seq = ? AND user_seq = ?",
            Boolean::class.java,
            rollingPaperSeq,
            userSeq
        )!!
    }

    protected fun findRollingPaperPasswordFailureRows(rollingPaperSeq: Long): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList(
            "SELECT * FROM rolling_paper_password_failure WHERE rolling_paper_seq = ? ORDER BY user_seq",
            rollingPaperSeq
        )
    }

    protected fun updateRollingPaperDeletion(
        rollingPaperId: String,
        deletedAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE rolling_paper SET deleted = TRUE, deleted_at = ? WHERE id = ?",
            Timestamp.valueOf(deletedAt),
            rollingPaperId
        )
    }

    protected fun findRollingPaperDeleted(rollingPaperId: String): Boolean {
        return jdbcTemplate.queryForObject(
            "SELECT deleted FROM rolling_paper WHERE id = ?",
            Boolean::class.java,
            rollingPaperId
        )
    }

    protected fun findRollingPaperDeletedAt(rollingPaperId: String): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT deleted_at FROM rolling_paper WHERE id = ?",
            LocalDateTime::class.java,
            rollingPaperId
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

    protected fun findPostItRow(postItId: String): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT rolling_paper_seq, author_user_seq, anonymous_key_hash, author_name, content, color_code, display_style, text_size, position_x, position_y, width, height, rotation FROM rolling_paper_post_it WHERE id = ?",
            postItId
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

    protected fun findPostItDeleted(postItId: String): Boolean {
        return jdbcTemplate.queryForObject(
            "SELECT deleted FROM rolling_paper_post_it WHERE id = ?",
            Boolean::class.java,
            postItId
        )
    }

    protected fun findPostItDeletedAt(postItId: String): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT deleted_at FROM rolling_paper_post_it WHERE id = ?",
            LocalDateTime::class.java,
            postItId
        )
    }

    protected fun findRollingPaperRow(rollingPaperId: String): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT seq, user_seq, paper_type, title, description, background_color, background_pattern, share_token, link_status, password_hash FROM rolling_paper WHERE id = ?",
            rollingPaperId
        )
    }

    protected fun findPersonalRollingPaperRows(userSeq: Long): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList(
            "SELECT title, background_color, background_pattern FROM rolling_paper WHERE user_seq = ? AND paper_type = 'PERSONAL'",
            userSeq
        )
    }

    protected fun countRollingPapersByUserSeq(userSeq: Long): Int {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM rolling_paper WHERE user_seq = ?",
            Int::class.java,
            userSeq
        )
    }

    protected fun findMemberUserSeqs(rollingPaperSeq: Long): List<Long> {
        return jdbcTemplate.queryForList(
            "SELECT user_seq FROM rolling_paper_member WHERE rolling_paper_seq = ? AND deleted = FALSE",
            Long::class.java,
            rollingPaperSeq
        )
    }

    protected fun findPostItReportRows(postItId: String): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList(
            "SELECT r.reporter_user_seq, r.status, r.reason_code, r.detail FROM rolling_paper_post_it_report r JOIN rolling_paper_post_it p ON p.seq = r.rolling_paper_post_it_seq WHERE p.id = ?",
            postItId
        )
    }

    protected fun insertFriends(
        source: Long,
        target: Long,
        deleted: Boolean
    ) {
        listOf(source to target, target to source).forEach { (rowSource, rowTarget) ->
            jdbcTemplate.update(
                "INSERT INTO friend (source_seq, target_seq, deleted) VALUES (?, ?, ?)",
                rowSource,
                rowTarget,
                deleted
            )
        }
    }

    protected fun updateFriendMemo(
        source: Long,
        target: Long,
        memo: String
    ) {
        jdbcTemplate.update(
            "UPDATE friend SET memo = ? WHERE source_seq = ? AND target_seq = ?",
            memo,
            source,
            target
        )
    }

    protected fun findFriendMemo(
        source: Long,
        target: Long
    ): String? {
        return jdbcTemplate.queryForObject(
            "SELECT memo FROM friend WHERE source_seq = ? AND target_seq = ?",
            String::class.java,
            source,
            target
        )
    }

    protected fun updateUserStatusMessage(
        userSeq: Long,
        statusMessage: String
    ) {
        jdbcTemplate.update(
            "UPDATE user SET status_message = ? WHERE seq = ?",
            statusMessage,
            userSeq
        )
    }

    protected fun updateFriendDeletedAt(deletedAt: LocalDateTime) {
        jdbcTemplate.update(
            "UPDATE friend SET deleted = TRUE, deleted_at = ?",
            Timestamp.valueOf(deletedAt)
        )
    }

    protected fun findFriendDeletedAt(): LocalDateTime? {
        val deletedAts = jdbcTemplate.queryForList(
            "SELECT deleted_at FROM friend",
            LocalDateTime::class.java
        )
        return deletedAts.firstOrNull()
    }

    protected fun insertFriendRequest(
        requesterUserSeq: Long,
        receiverUserSeq: Long,
        status: String
    ) {
        jdbcTemplate.update(
            "INSERT INTO friend_request (requester_user_seq, receiver_user_seq, status) VALUES (?, ?, ?)",
            requesterUserSeq,
            receiverUserSeq,
            status
        )
    }

    protected fun insertUserBlock(
        blockerUserSeq: Long,
        blockedUserSeq: Long
    ) {
        jdbcTemplate.update(
            "INSERT INTO user_block (blocker_user_seq, blocked_user_seq) VALUES (?, ?)",
            blockerUserSeq,
            blockedUserSeq
        )
    }

    protected fun findFriendRequestSeq(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ): Long {
        return jdbcTemplate.queryForObject(
            "SELECT seq FROM friend_request WHERE requester_user_seq = ? AND receiver_user_seq = ?",
            Long::class.java,
            requesterUserSeq,
            receiverUserSeq
        )
    }

    protected fun updateUserDeleted(userSeq: Long) {
        jdbcTemplate.update(
            "UPDATE user SET deleted = TRUE WHERE seq = ?",
            userSeq
        )
    }

    protected fun updateUserBlockDeleted() {
        jdbcTemplate.update("UPDATE user_block SET deleted = TRUE")
    }

    protected fun findUserBlockRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT blocker_user_seq, blocked_user_seq, deleted FROM user_block")
    }

    protected fun findUserFriendListPublic(userSeq: Long): Boolean {
        return jdbcTemplate.queryForObject(
            "SELECT friend_list_public FROM user WHERE seq = ?",
            Boolean::class.java,
            userSeq
        )
    }

    protected fun findUserInvitationAutoFriend(userSeq: Long): Boolean {
        return jdbcTemplate.queryForObject(
            "SELECT invitation_auto_friend FROM user WHERE seq = ?",
            Boolean::class.java,
            userSeq
        )
    }

    protected fun findUserPaperWelcomeSeen(userSeq: Long): Boolean {
        return jdbcTemplate.queryForObject(
            "SELECT paper_welcome_seen FROM user WHERE seq = ?",
            Boolean::class.java,
            userSeq
        )
    }

    protected fun findUserPaperCoachSeen(userSeq: Long): Boolean {
        return jdbcTemplate.queryForObject(
            "SELECT paper_coach_seen FROM user WHERE seq = ?",
            Boolean::class.java,
            userSeq
        )
    }

    protected fun updateUserPaperGuideSeen(userSeq: Long) {
        jdbcTemplate.update(
            "UPDATE user SET paper_welcome_seen = TRUE, paper_coach_seen = TRUE WHERE seq = ?",
            userSeq
        )
    }

    protected fun updateUserInvitationAutoFriendOff(userSeq: Long) {
        jdbcTemplate.update(
            "UPDATE user SET invitation_auto_friend = FALSE WHERE seq = ?",
            userSeq
        )
    }

    protected fun updateUserFriendListPrivate(userSeq: Long) {
        jdbcTemplate.update(
            "UPDATE user SET friend_list_public = FALSE WHERE seq = ?",
            userSeq
        )
    }

    protected fun updateUserFriendListPublic(userSeq: Long) {
        jdbcTemplate.update(
            "UPDATE user SET friend_list_public = TRUE WHERE seq = ?",
            userSeq
        )
    }

    protected fun findFriendInvitationTokens(inviterUserSeq: Long): List<String> {
        return jdbcTemplate.queryForList(
            "SELECT token FROM friend_invitation WHERE inviter_user_seq = ?",
            String::class.java,
            inviterUserSeq
        )
    }

    protected fun findGuestNoteRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT seq, sender_user_seq, content, signature, password_hash, link_token, expires_at FROM guest_note ORDER BY seq")
    }

    protected fun findGuestNoteLockRow(guestNoteSeq: Long): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT failed_attempt_count, locked_until FROM guest_note WHERE seq = ?",
            guestNoteSeq
        )
    }

    protected fun updateGuestNoteFailedAttemptCount(
        guestNoteSeq: Long,
        failedAttemptCount: Int
    ) {
        jdbcTemplate.update(
            "UPDATE guest_note SET failed_attempt_count = ? WHERE seq = ?",
            failedAttemptCount,
            guestNoteSeq
        )
    }

    protected fun updateGuestNoteExpiresAt(
        guestNoteSeq: Long,
        expiresAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE guest_note SET expires_at = ? WHERE seq = ?",
            Timestamp.valueOf(expiresAt),
            guestNoteSeq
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

    protected fun updateGuestNoteDeleted(guestNoteSeq: Long) {
        jdbcTemplate.update(
            "UPDATE guest_note SET deleted = TRUE WHERE seq = ?",
            guestNoteSeq
        )
    }

    protected fun findGuestNoteAcceptRow(guestNoteSeq: Long): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT accepted_user_seq, accepted_note_seq, accepted_at FROM guest_note WHERE seq = ?",
            guestNoteSeq
        )
    }

    protected fun findNoteCreatedAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT created_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    protected fun findShortUrlRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT code, target_type, target_token FROM short_url")
    }

    protected fun updateShortUrlDeleted() {
        jdbcTemplate.update("UPDATE short_url SET deleted = TRUE")
    }

    protected fun insertShortUrl(
        code: String,
        targetType: String,
        targetToken: String
    ) {
        jdbcTemplate.update(
            "INSERT INTO short_url (code, target_type, target_token) VALUES (?, ?, ?)",
            code,
            targetType,
            targetToken
        )
    }

    protected fun findFriendRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT source_seq, target_seq, deleted FROM friend ORDER BY source_seq")
    }

    protected fun findFriendRequestStatus(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ): String? {
        val statuses = jdbcTemplate.queryForList(
            "SELECT status FROM friend_request WHERE requester_user_seq = ? AND receiver_user_seq = ?",
            String::class.java,
            requesterUserSeq,
            receiverUserSeq
        )
        return statuses.firstOrNull()
    }

    protected fun insertRollingPaperInvitation(
        rollingPaperSeq: Long,
        inviterUserSeq: Long,
        inviteeUserSeq: Long,
        status: String
    ): Long {
        jdbcTemplate.update(
            "INSERT INTO rolling_paper_invitation (rolling_paper_seq, inviter_user_seq, invitee_user_seq, status) VALUES (?, ?, ?, ?)",
            rollingPaperSeq,
            inviterUserSeq,
            inviteeUserSeq,
            status
        )
        return findRollingPaperInvitationSeq(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = inviteeUserSeq
        )
    }

    protected fun findRollingPaperInvitationSeq(
        rollingPaperSeq: Long,
        inviteeUserSeq: Long
    ): Long {
        return jdbcTemplate.queryForObject(
            "SELECT seq FROM rolling_paper_invitation WHERE rolling_paper_seq = ? AND invitee_user_seq = ?",
            Long::class.java,
            rollingPaperSeq,
            inviteeUserSeq
        )
    }

    protected fun findRollingPaperInvitationStatus(
        rollingPaperSeq: Long,
        inviteeUserSeq: Long
    ): String? {
        val statuses = jdbcTemplate.queryForList(
            "SELECT status FROM rolling_paper_invitation WHERE rolling_paper_seq = ? AND invitee_user_seq = ?",
            String::class.java,
            rollingPaperSeq,
            inviteeUserSeq
        )
        return statuses.firstOrNull()
    }

    protected fun findRollingPaperInvitationInviterUserSeq(
        rollingPaperSeq: Long,
        inviteeUserSeq: Long
    ): Long? {
        val inviterUserSeqs = jdbcTemplate.queryForList(
            "SELECT inviter_user_seq FROM rolling_paper_invitation WHERE rolling_paper_seq = ? AND invitee_user_seq = ?",
            Long::class.java,
            rollingPaperSeq,
            inviteeUserSeq
        )
        return inviterUserSeqs.firstOrNull()
    }

    protected fun countRollingPaperInvitations(rollingPaperSeq: Long): Int {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM rolling_paper_invitation WHERE rolling_paper_seq = ?",
            Int::class.java,
            rollingPaperSeq
        )
    }

    protected fun countUsers(): Long? {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user",
            Long::class.java
        )
    }

    protected fun countUserSocialAccountsByProviderSubject(providerSubject: String): Long? {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user_social_account WHERE provider = 'kakao' AND provider_subject = ?",
            Long::class.java,
            providerSubject
        )
    }

    protected fun countUserSocialAccountsByUserSeq(userSeq: Long): Long? {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user_social_account WHERE user_seq = ?",
            Long::class.java,
            userSeq
        )
    }

    protected fun findUserSocialAccountDeletedByUserSeq(userSeq: Long): List<Boolean> {
        return jdbcTemplate.queryForList(
            "SELECT deleted FROM user_social_account WHERE user_seq = ?",
            Boolean::class.java,
            userSeq
        )
    }

    protected fun findNotificationMessages(userSeq: Long): List<String> {
        return jdbcTemplate.queryForList(
            "SELECT message FROM notification WHERE user_seq = ?",
            String::class.java,
            userSeq
        )
    }

    protected fun findUserRow(userSeq: Long): Map<String, Any?> {
        return jdbcTemplate.queryForMap(
            "SELECT nickname, phone_number, status_message, deleted FROM user WHERE seq = ?",
            userSeq
        )
    }

    protected fun countUsersByUserSeq(userSeq: Long): Long? {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user WHERE seq = ?",
            Long::class.java,
            userSeq
        )
    }

    protected fun insertUserTermsAgreement(
        userSeq: Long,
        termsCode: String,
        termsVersion: String
    ) {
        jdbcTemplate.update(
            "INSERT INTO user_terms_agreement (user_seq, terms_code, terms_version) VALUES (?, ?, ?)",
            userSeq,
            termsCode,
            termsVersion
        )
    }

    protected fun insertCurrentTermsAgreements(userSeq: Long) {
        TermsCode.entries.forEach {
            insertUserTermsAgreement(
                userSeq = userSeq,
                termsCode = it.name,
                termsVersion = it.version
            )
        }
    }

    protected fun deleteUserTermsAgreements(userSeq: Long) {
        jdbcTemplate.update(
            "DELETE FROM user_terms_agreement WHERE user_seq = ?",
            userSeq
        )
    }

    protected fun findUserTermsAgreementRows(userSeq: Long): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList(
            "SELECT terms_code, terms_version, created_at FROM user_terms_agreement WHERE user_seq = ? ORDER BY terms_code",
            userSeq
        )
    }

    protected fun updateUserPhoneNumber(
        userSeq: Long,
        phoneNumber: String
    ) {
        jdbcTemplate.update(
            "UPDATE user SET phone_number = ? WHERE seq = ?",
            phoneNumber,
            userSeq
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

    protected fun updateProviderSubject(
        providerSubject: String,
        newProviderSubject: String
    ) {
        jdbcTemplate.update(
            "UPDATE user_social_account SET provider_subject = ? WHERE provider_subject = ?",
            newProviderSubject,
            providerSubject
        )
    }

    protected fun createFakeNickname(subject: String): String {
        return "카카오$subject"
    }

    protected fun findNoteRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT seq, sender_user_seq, recipient_user_seq, content, signature FROM note ORDER BY seq")
    }

    protected fun insertNote(
        senderUserSeq: Long,
        recipientUserSeq: Long,
        content: String,
        createdAt: LocalDateTime,
        readAt: LocalDateTime?
    ): Long {
        jdbcTemplate.update(
            "INSERT INTO note (sender_user_seq, recipient_user_seq, content, signature, created_at, read_at) VALUES (?, ?, ?, '지민', ?, ?)",
            senderUserSeq,
            recipientUserSeq,
            content,
            Timestamp.valueOf(createdAt),
            readAt?.let { Timestamp.valueOf(it) }
        )
        return jdbcTemplate.queryForObject(
            "SELECT MAX(seq) FROM note",
            Long::class.java
        )!!
    }

    protected fun findNoteReadAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT read_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    protected fun findNoteRecipientTrashedAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT recipient_trashed_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    protected fun updateNoteRecipientTrashedAt(
        noteSeq: Long,
        trashedAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE note SET recipient_trashed_at = ? WHERE seq = ?",
            Timestamp.valueOf(trashedAt),
            noteSeq
        )
    }

    protected fun findNoteSenderTrashedAt(noteSeq: Long): LocalDateTime? {
        return jdbcTemplate.queryForObject(
            "SELECT sender_trashed_at FROM note WHERE seq = ?",
            LocalDateTime::class.java,
            noteSeq
        )
    }

    protected fun updateNoteSenderTrashedAt(
        noteSeq: Long,
        trashedAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE note SET sender_trashed_at = ? WHERE seq = ?",
            Timestamp.valueOf(trashedAt),
            noteSeq
        )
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

    protected fun updateNoteRecipientDeletedAt(
        noteSeq: Long,
        deletedAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE note SET recipient_deleted_at = ? WHERE seq = ?",
            Timestamp.valueOf(deletedAt),
            noteSeq
        )
    }

    protected fun findNoteDraftRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT user_seq, draft_id, recipient_user_seq, content, signature, saved_at FROM note_draft ORDER BY seq")
    }

    protected fun insertNoteDraft(
        userSeq: Long,
        recipientUserSeq: Long?,
        content: String,
        savedAt: LocalDateTime,
        draftId: String = "615d7027-7dc2-49b7-a952-9e341fb39337"
    ) {
        jdbcTemplate.update(
            "INSERT INTO note_draft (user_seq, draft_id, recipient_user_seq, content, signature, saved_at) VALUES (?, ?, ?, ?, '지민', ?)",
            userSeq,
            draftId,
            recipientUserSeq,
            content,
            Timestamp.valueOf(savedAt)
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

    protected fun updateNoteReportedAt(
        noteSeq: Long,
        reportedAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE note SET reported_at = ? WHERE seq = ?",
            Timestamp.valueOf(reportedAt),
            noteSeq
        )
    }

    protected fun findInquiryRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT seq, user_seq, inquiry_type, title, content FROM inquiry ORDER BY seq")
    }

    protected fun insertInquiry(
        userSeq: Long,
        title: String
    ): Long {
        val keyHolder = GeneratedKeyHolder()
        jdbcTemplate.update(
            { connection ->
                connection.prepareStatement(
                    "INSERT INTO inquiry (user_seq, inquiry_type, title, content) VALUES (?, 'USAGE', ?, '문의 내용을 열 글자 넘게 적습니다.')",
                    arrayOf("seq")
                ).apply {
                    setLong(1, userSeq)
                    setString(2, title)
                }
            },
            keyHolder
        )
        return keyHolder.key!!.toLong()
    }

    protected fun updateInquiryAnswer(
        inquirySeq: Long,
        answerContent: String,
        answeredAt: LocalDateTime
    ) {
        jdbcTemplate.update(
            "UPDATE inquiry SET answer_content = ?, answered_at = ? WHERE seq = ?",
            answerContent,
            Timestamp.valueOf(answeredAt),
            inquirySeq
        )
    }

    protected fun findImageRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT image_type, target_seq, sort_order, object_key, file_id, content_type, file_size FROM image ORDER BY image_type, target_seq, sort_order")
    }

    protected fun findImageUploadRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList("SELECT user_seq, file_id, object_key, content_type, file_size, attached FROM image_upload ORDER BY seq")
    }

    protected fun insertImage(
        imageType: String,
        targetSeq: Long,
        fileId: String
    ) {
        jdbcTemplate.update(
            "INSERT INTO image (image_type, target_seq, sort_order, object_key, file_id, content_type, file_size) VALUES (?, ?, 1, ?, ?, 'image/png', 10)",
            imageType,
            targetSeq,
            "notes/$fileId.png",
            fileId
        )
        // 실제 첨부처럼 같은 파일의 업로드 기록을 연결 상태로 바꾼다.
        jdbcTemplate.update("UPDATE image_upload SET attached = TRUE WHERE file_id = ?", fileId)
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

    private fun stubKakaoOAuthClient() {
        every { kakaoOAuthClient.createAuthorizationUrl(state = any()) } answers { "$FAKE_AUTHORIZATION_URL?state=${firstArg<String>()}" }
        every { kakaoOAuthClient.findAccessTokenByCode(code = any()) } answers { toFakeAccessToken(code = firstArg()) }
        every { kakaoOAuthClient.findUserByAccessToken(accessToken = any()) } answers { toFakeKakaoUser(accessToken = firstArg()) }
    }

    private fun toFakeAccessToken(code: String): String {
        if (code == UNAVAILABLE_CODE) {
            throw KakaoOAuthException(
                message = "가짜 카카오가 응답하지 않았습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        if (code == REDIRECT_URI_MISMATCH_CODE) {
            throw KakaoOAuthException(
                message = "가짜 카카오가 등록되지 않은 돌아갈 주소를 거절했습니다.",
                statusCode = KAKAO_ERROR_STATUS_CODE,
                errorCode = REDIRECT_URI_MISMATCH_ERROR_CODE,
                cause = null
            )
        }
        if (!code.startsWith(VALID_CODE_PREFIX)) {
            throw KakaoOAuthException(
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
