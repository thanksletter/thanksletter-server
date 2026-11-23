package com.thanksletter.app.common

import java.sql.Timestamp
import java.time.LocalDateTime
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.ConnectionCallback
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

@SpringBootTest
@ActiveProfiles(profiles = ["test"])
abstract class DatabaseTestBase {

    companion object {
        private const val ALLOWED_ORIGIN = "https://thanksletter.example.com"
        private const val SHARE_TOKEN_LENGTH = 32
        private const val ANONYMOUS_KEY_HASH_LENGTH = 64
        private val CREATE_ORDER_TABLE_NAMES = listOf(
            "rolling_paper",
            "rolling_paper_post_it"
        )

        private var tablesCreated = false

        @JvmStatic
        @DynamicPropertySource
        fun registerProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.jpa.open-in-view") { false }
            registry.add("cors.allowed-origins") { ALLOWED_ORIGIN }
        }
    }

    @Autowired
    protected lateinit var jdbcTemplate: JdbcTemplate

    @BeforeEach
    fun initialize() {
        createTablesOnce()
        truncateTables()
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

    private fun createTablesOnce() {
        if (tablesCreated) {
            return
        }
        jdbcTemplate.execute(
            ConnectionCallback { connection ->
                connection.createStatement().use { statement ->
                    CREATE_ORDER_TABLE_NAMES.forEach { statement.execute("DROP TABLE IF EXISTS $it") }
                    TableSchema.readCreateTableStatements(tableNames = CREATE_ORDER_TABLE_NAMES).forEach { statement.execute(it) }
                }
            }
        )
        tablesCreated = true
    }

    private fun truncateTables() {
        jdbcTemplate.execute(
            ConnectionCallback { connection ->
                connection.createStatement().use { statement ->
                    CREATE_ORDER_TABLE_NAMES.forEach { statement.execute("TRUNCATE TABLE $it") }
                }
            }
        )
    }
}
