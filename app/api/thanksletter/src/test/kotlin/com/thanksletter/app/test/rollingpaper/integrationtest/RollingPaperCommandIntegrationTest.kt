package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperUpdateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.RESTORABLE_DURATION
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperLinkStatus.CLOSED
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperLinkStatus.OPEN
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 수정, 공유 링크 공개 상태 변경, 삭제, 복구 통합 테스트")
internal class RollingPaperCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val MISSING_ROLLING_PAPER_ID = "zZ9yY8xX7w"
        private const val UPDATED_TITLE = "개발팀 송년회"
        private const val UPDATED_DESCRIPTION = "한 해 고마웠어요"
        private val DELETED_AT: Instant = Instant.parse("2026-11-27T12:00:00.123456Z")
        private val EARLIER_DELETED_AT: LocalDateTime = LocalDateTime.of(2026, 11, 27, 11, 0)
    }

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Test
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 수정하면 제목, 설명, 배경이 변경된다.")
    fun ownerRollingPaperUpdateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        rollingPaperCommandService.updateRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = createCommand(rollingPaperId = ROLLING_PAPER_ID)
        )

        val rollingPaper = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)
        assertAll(
            { assertEquals(UPDATED_TITLE, rollingPaper["title"]) },
            { assertEquals(UPDATED_DESCRIPTION, rollingPaper["description"]) },
            { assertEquals(MINT.name, rollingPaper["background_color"]) },
            { assertEquals(GRID.name, rollingPaper["background_pattern"]) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 수정하면 CommonException이 발생한다.")
    fun forbiddenRollingPaperUpdateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = createCommand(rollingPaperId = ROLLING_PAPER_ID)
            )
        }

        val rollingPaper = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)
        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CREAM.name, rollingPaper["background_color"]) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼를 수정하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperUpdateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createCommand(rollingPaperId = ROLLING_PAPER_ID)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 수정하면 RollingPaperTypeException이 발생한다.")
    fun missingRollingPaperUpdateTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createCommand(rollingPaperId = MISSING_ROLLING_PAPER_ID)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 공개를 중지하면 공유 링크가 공개 중지 상태로 저장된다.")
    fun ownerLinkCloseTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperLinkStatusUpdateCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                linkStatus = CLOSED
            )
        )

        assertEquals(CLOSED.name, findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["link_status"])
    }

    @Test
    @DisplayName(value = "공개를 중지한 롤링 페이퍼를 다시 공개하면 같은 공유 링크가 공개 상태로 저장된다.")
    fun ownerLinkReopenTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)
        val shareToken = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"]

        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperLinkStatusUpdateCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                linkStatus = OPEN
            )
        )

        val rollingPaper = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)
        assertAll(
            { assertEquals(OPEN.name, rollingPaper["link_status"]) },
            { assertEquals(shareToken, rollingPaper["share_token"]) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공개를 중지하면 CommonException이 발생한다.")
    fun forbiddenLinkCloseTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.updateRollingPaperLinkStatus(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperLinkStatusUpdateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    linkStatus = CLOSED
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(OPEN.name, findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["link_status"]) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 공개를 중지하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperLinkCloseTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaperLinkStatus(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = RollingPaperLinkStatusUpdateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    linkStatus = CLOSED
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 삭제하면 삭제 시각이 마이크로초까지 저장되고 멤버는 그대로 남는다.")
    fun ownerGroupRollingPaperDeleteTest() {
        val rollingPaperSeq = insertGroupRollingPaper()
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )

        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperDeleteCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                deletedAt = DELETED_AT
            )
        )

        assertAll(
            { assertTrue(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID)) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findRollingPaperDeletedAt(rollingPaperId = ROLLING_PAPER_ID)) },
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기를 삭제하면 RollingPaperTypeException이 발생한다.")
    fun personalRollingPaperDeleteTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = RollingPaperDeleteCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(PERSONAL_ROLLING_PAPER_UNDELETABLE, exception.codeAndMessage) },
            { assertFalse(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만들지 않은 사용자가 삭제하면 CommonException이 발생한다.")
    fun forbiddenRollingPaperDeleteTest() {
        insertGroupRollingPaper()

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperDeleteCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertFalse(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID)) }
        )
    }

    @Test
    @DisplayName(value = "이미 삭제한 함께 쓰기를 다시 삭제해도 처음 삭제 시각이 유지된다.")
    fun alreadyDeletedRollingPaperDeleteTest() {
        insertGroupRollingPaper()
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = EARLIER_DELETED_AT
        )

        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperDeleteCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                deletedAt = DELETED_AT
            )
        )

        assertEquals(EARLIER_DELETED_AT, findRollingPaperDeletedAt(rollingPaperId = ROLLING_PAPER_ID))
    }

    @Test
    @DisplayName(value = "삭제한 지 10초가 되는 시각에 복구하면 함께 쓰기가 복구된다.")
    fun rollingPaperRestoreTest() {
        insertGroupRollingPaper()
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        rollingPaperCommandService.restoreRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperRestoreCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                restoredAt = DELETED_AT.plus(RESTORABLE_DURATION)
            )
        )

        assertAll(
            { assertFalse(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID)) },
            { assertNull(findRollingPaperDeletedAt(rollingPaperId = ROLLING_PAPER_ID)) }
        )
    }

    @Test
    @DisplayName(value = "나노초까지 있는 시각으로 삭제하고 정확히 10초 뒤에 복구해도 함께 쓰기가 복구된다.")
    fun nanosecondDeletedAtRollingPaperRestoreTest() {
        insertGroupRollingPaper()
        val deletedAt = DELETED_AT.plusNanos(100)
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperDeleteCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                deletedAt = deletedAt
            )
        )

        rollingPaperCommandService.restoreRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperRestoreCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                restoredAt = deletedAt.plus(RESTORABLE_DURATION)
            )
        )

        assertFalse(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID))
    }

    @Test
    @DisplayName(value = "삭제한 지 10초가 지나서 복구하면 RollingPaperTypeException이 발생한다.")
    fun expiredRollingPaperRestoreTest() {
        insertGroupRollingPaper()
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = RollingPaperRestoreCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    restoredAt = DELETED_AT.plus(RESTORABLE_DURATION).plusNanos(1_000)
                )
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_RESTORE_EXPIRED, exception.codeAndMessage) },
            { assertTrue(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID)) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기를 만들지 않은 사용자가 복구하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperOtherUserRestoreTest() {
        insertGroupRollingPaper()
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperRestoreCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    restoredAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID)) }
        )
    }

    @Test
    @DisplayName(value = "삭제되지 않은 함께 쓰기를 복구하면 변경되지 않는다.")
    fun notDeletedRollingPaperRestoreTest() {
        insertGroupRollingPaper()

        rollingPaperCommandService.restoreRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperRestoreCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                restoredAt = DELETED_AT
            )
        )

        assertAll(
            { assertFalse(findRollingPaperDeleted(rollingPaperId = ROLLING_PAPER_ID)) },
            { assertNull(findRollingPaperDeletedAt(rollingPaperId = ROLLING_PAPER_ID)) }
        )
    }

    private fun insertGroupRollingPaper(): Long {
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        return rollingPaperSeq
    }

    private fun createCommand(rollingPaperId: String): RollingPaperUpdateCommand {
        return RollingPaperUpdateCommand(
            rollingPaperId = rollingPaperId,
            title = UPDATED_TITLE,
            description = UPDATED_DESCRIPTION,
            backgroundColor = MINT,
            backgroundPattern = GRID
        )
    }
}
