package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_DELETE_FORBIDDEN
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_FORBIDDEN
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.domain.rollingpaper.RollingPaperPostIt.Companion.RESTORABLE_DURATION
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 포스트잇 삭제, 복구 통합 테스트")
internal class RollingPaperPostItCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val AUTHOR_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val DELETED_ROLLING_PAPER_ID = "rpDel12345"
        private const val POST_IT_ID = "aB3xK9pQ2m"
        private const val MISSING_POST_IT_ID = "zZ9yY8xX7w"
        private const val CONCURRENT_REQUEST_COUNT = 5
        private val DELETED_AT: Instant = Instant.parse("2026-11-23T12:00:00.123456Z")
    }

    @Autowired
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    private var rollingPaperSeq = 0L

    @BeforeEach
    fun setUp() {
        rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
    }

    @Test
    @DisplayName(value = "작성자가 포스트잇을 삭제하면 삭제 시각이 마이크로초까지 저장된다.")
    fun authorPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            command = RollingPaperPostItDeleteCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        assertAll(
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 다른 사람의 포스트잇을 삭제할 수 있다.")
    fun ownerOtherPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            command = RollingPaperPostItDeleteCommand(
                userSeq = OWNER_USER_SEQ,
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        assertTrue(findPostItDeleted(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 익명 포스트잇을 삭제할 수 있다.")
    fun ownerAnonymousPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = null
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            command = RollingPaperPostItDeleteCommand(
                userSeq = OWNER_USER_SEQ,
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        assertTrue(findPostItDeleted(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun otherUserPostItDeleteForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                command = RollingPaperPostItDeleteCommand(
                    userSeq = OTHER_USER_SEQ,
                    postItId = POST_IT_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_DELETE_FORBIDDEN, exception.codeAndMessage) },
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun missingPostItDeleteTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                command = RollingPaperPostItDeleteCommand(
                    userSeq = AUTHOR_USER_SEQ,
                    postItId = MISSING_POST_IT_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItDeleteTest() {
        val deletedRollingPaperSeq = insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = deletedRollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                command = RollingPaperPostItDeleteCommand(
                    userSeq = AUTHOR_USER_SEQ,
                    postItId = POST_IT_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "이미 삭제한 포스트잇을 다시 삭제해도 처음 삭제 시각이 유지된다.")
    fun deletedPostItDeleteAgainTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            command = RollingPaperPostItDeleteCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            command = RollingPaperPostItDeleteCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT.plusSeconds(60)
            )
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findPostItDeletedAt(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 이미 삭제된 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun otherUserDeletedPostItDeleteForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                command = RollingPaperPostItDeleteCommand(
                    userSeq = OTHER_USER_SEQ,
                    postItId = POST_IT_ID,
                    deletedAt = DELETED_AT.plusSeconds(60)
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_DELETE_FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "복구한 포스트잇을 다시 삭제하면 새 삭제 시각이 저장된다.")
    fun restoredPostItDeleteAgainTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            command = RollingPaperPostItDeleteCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            command = RollingPaperPostItRestoreCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT.plusSeconds(5)
            )
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            command = RollingPaperPostItDeleteCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT.plusSeconds(60)
            )
        )

        assertAll(
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT.plusSeconds(60), UTC), findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "같은 포스트잇의 동시 삭제 요청이 모두 성공한다. 포스트잇이 삭제 상태로 저장된다.")
    fun concurrentPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) { index ->
                {
                    rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                        command = RollingPaperPostItDeleteCommand(
                            userSeq = AUTHOR_USER_SEQ,
                            postItId = POST_IT_ID,
                            deletedAt = DELETED_AT.plusSeconds(index.toLong())
                        )
                    )
                }
            }
        )

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 지 10초가 되는 시각에 복구하면 포스트잇이 복구된다.")
    fun postItRestoreWithinTimeTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            command = RollingPaperPostItRestoreCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT.plus(RESTORABLE_DURATION)
            )
        )

        assertAll(
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertNull(findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 다른 사람의 포스트잇을 복구할 수 있다.")
    fun ownerPostItRestoreTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            command = RollingPaperPostItRestoreCommand(
                userSeq = OWNER_USER_SEQ,
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT
            )
        )

        assertFalse(findPostItDeleted(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "삭제한 지 10초가 지나서 복구하면 RollingPaperTypeException이 발생한다.")
    fun postItRestoreAfterTimeTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                command = RollingPaperPostItRestoreCommand(
                    userSeq = AUTHOR_USER_SEQ,
                    postItId = POST_IT_ID,
                    restoredAt = DELETED_AT.plus(RESTORABLE_DURATION).plusNanos(1_000)
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_RESTORE_EXPIRED, exception.codeAndMessage) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 복구하면 RollingPaperTypeException이 발생한다.")
    fun otherUserPostItRestoreForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                command = RollingPaperPostItRestoreCommand(
                    userSeq = OTHER_USER_SEQ,
                    postItId = POST_IT_ID,
                    restoredAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_RESTORE_FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 복구하면 RollingPaperTypeException이 발생한다.")
    fun missingPostItRestoreTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                command = RollingPaperPostItRestoreCommand(
                    userSeq = AUTHOR_USER_SEQ,
                    postItId = MISSING_POST_IT_ID,
                    restoredAt = DELETED_AT
                )
            )
        }

        assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제되지 않은 포스트잇을 복구하면 변경되지 않는다.")
    fun activePostItRestoreTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            command = RollingPaperPostItRestoreCommand(
                userSeq = AUTHOR_USER_SEQ,
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT
            )
        )

        assertAll(
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertNull(findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 복구하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItRestoreTest() {
        val deletedRollingPaperSeq = insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = deletedRollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                command = RollingPaperPostItRestoreCommand(
                    userSeq = AUTHOR_USER_SEQ,
                    postItId = POST_IT_ID,
                    restoredAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }
}
