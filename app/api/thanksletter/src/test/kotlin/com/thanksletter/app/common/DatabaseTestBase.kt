package com.thanksletter.app.common

import com.redis.testcontainers.RedisContainer
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.sql.Timestamp
import java.time.LocalDateTime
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
import org.testcontainers.utility.DockerImageName

@SpringBootTest
@ActiveProfiles(profiles = ["test"])
abstract class DatabaseTestBase {

    companion object {
        private const val ALLOWED_ORIGIN = "https://thanksletter.example.com"
        const val SHORT_URL_BASE_URL = "https://tl.example"
        const val SHORT_URL_REDIRECT_BASE_URL = "https://client.example"
        private const val SHARE_TOKEN_LENGTH = 32
        private const val ANONYMOUS_KEY_HASH_LENGTH = 64
        private const val REDIS_IMAGE = "redis:7.2-bookworm"
        private val CREATE_ORDER_TABLE_NAMES = listOf(
            "user",
            "user_social_account",
            "user_block",
            "friend",
            "friend_request",
            "friend_invitation",
            "short_url",
            "rolling_paper",
            "rolling_paper_member",
            "rolling_paper_post_it",
            "rolling_paper_post_it_report"
        )

        private val redisContainer: RedisContainer = RedisContainer(DockerImageName.parse(REDIS_IMAGE)).apply { start() }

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
        }
    }

    @Autowired
    protected lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var stringRedisTemplate: StringRedisTemplate

    @BeforeEach
    fun initialize() {
        createTablesOnce()
        truncateTables()
        flushRedis()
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
        val rollingPaperSeq = jdbcTemplate.queryForObject(
            "SELECT seq FROM rolling_paper WHERE id = ?",
            Long::class.java,
            rollingPaperId
        )
        return rollingPaperSeq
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
        val deleted = jdbcTemplate.queryForObject(
            "SELECT deleted FROM rolling_paper WHERE id = ?",
            Boolean::class.java,
            rollingPaperId
        )
        return deleted
    }

    protected fun findRollingPaperDeletedAt(rollingPaperId: String): LocalDateTime? {
        val deletedAt: LocalDateTime? = jdbcTemplate.queryForObject(
            "SELECT deleted_at FROM rolling_paper WHERE id = ?",
            LocalDateTime::class.java,
            rollingPaperId
        )
        return deletedAt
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
        val postIt = jdbcTemplate.queryForMap(
            "SELECT rolling_paper_seq, author_user_seq, anonymous_key_hash, author_name, content, color_code, display_style, text_size, position_x, position_y, width, height, rotation FROM rolling_paper_post_it WHERE id = ?",
            postItId
        )
        return postIt
    }

    protected fun createThanksLetterUser(userSeq: Long): ThanksLetterUser {
        val thanksLetterUser = ThanksLetterUser.of(
            userSeq = userSeq,
            sessionId = "session-$userSeq"
        )
        return thanksLetterUser
    }

    protected fun findPostItDeleted(postItId: String): Boolean {
        val deleted = jdbcTemplate.queryForObject(
            "SELECT deleted FROM rolling_paper_post_it WHERE id = ?",
            Boolean::class.java,
            postItId
        )
        return deleted
    }

    protected fun findPostItDeletedAt(postItId: String): LocalDateTime? {
        val deletedAt: LocalDateTime? = jdbcTemplate.queryForObject(
            "SELECT deleted_at FROM rolling_paper_post_it WHERE id = ?",
            LocalDateTime::class.java,
            postItId
        )
        return deletedAt
    }

    protected fun findRollingPaperRow(rollingPaperId: String): Map<String, Any?> {
        val rollingPaper = jdbcTemplate.queryForMap(
            "SELECT seq, user_seq, paper_type, title, description, background_color, background_pattern, share_token, link_status, password_hash FROM rolling_paper WHERE id = ?",
            rollingPaperId
        )
        return rollingPaper
    }

    protected fun countRollingPapersByUserSeq(userSeq: Long): Int {
        val count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM rolling_paper WHERE user_seq = ?",
            Int::class.java,
            userSeq
        )
        return count
    }

    protected fun findMemberUserSeqs(rollingPaperSeq: Long): List<Long> {
        val userSeqs = jdbcTemplate.queryForList(
            "SELECT user_seq FROM rolling_paper_member WHERE rolling_paper_seq = ? AND deleted = FALSE",
            Long::class.java,
            rollingPaperSeq
        )
        return userSeqs
    }

    protected fun findPostItReportRows(postItId: String): List<Map<String, Any?>> {
        val reports = jdbcTemplate.queryForList(
            "SELECT r.reporter_user_seq, r.status, r.reason_code, r.detail FROM rolling_paper_post_it_report r JOIN rolling_paper_post_it p ON p.seq = r.rolling_paper_post_it_seq WHERE p.id = ?",
            postItId
        )
        return reports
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
        val friendRequestSeq = jdbcTemplate.queryForObject(
            "SELECT seq FROM friend_request WHERE requester_user_seq = ? AND receiver_user_seq = ?",
            Long::class.java,
            requesterUserSeq,
            receiverUserSeq
        )
        return friendRequestSeq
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
        val userBlocks = jdbcTemplate.queryForList("SELECT blocker_user_seq, blocked_user_seq, deleted FROM user_block")
        return userBlocks
    }

    protected fun findUserFriendListPublic(userSeq: Long): Boolean {
        val friendListPublic = jdbcTemplate.queryForObject(
            "SELECT friend_list_public FROM user WHERE seq = ?",
            Boolean::class.java,
            userSeq
        )
        return friendListPublic
    }

    protected fun findUserInvitationAutoFriend(userSeq: Long): Boolean {
        val invitationAutoFriend = jdbcTemplate.queryForObject(
            "SELECT invitation_auto_friend FROM user WHERE seq = ?",
            Boolean::class.java,
            userSeq
        )
        return invitationAutoFriend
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
        val tokens = jdbcTemplate.queryForList(
            "SELECT token FROM friend_invitation WHERE inviter_user_seq = ?",
            String::class.java,
            inviterUserSeq
        )
        return tokens
    }

    protected fun findShortUrlRows(): List<Map<String, Any?>> {
        val shortUrls = jdbcTemplate.queryForList("SELECT code, target_type, target_token FROM short_url")
        return shortUrls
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
        val friends = jdbcTemplate.queryForList("SELECT source_seq, target_seq, deleted FROM friend ORDER BY source_seq")
        return friends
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
}
