package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperUpdateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_MISMATCH
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.ACCEPTED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.OPEN
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.RESTORABLE_DURATION
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 수정, 공유 링크 공개 상태 변경, 공유 링크 재발급, 공유 링크 참여, 삭제, 복구, 나가기, 멤버 내보내기 통합 테스트")
internal class RollingPaperCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val MEMBER_USER_SEQ = 3L
        private const val MEMBER_POST_IT_ID = "aB3xK9pQ2m"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val JOIN_SHARE_TOKEN = "rpAbc12345xxxxxxxxxxxxxxxxxxxxxx"
        private const val JOIN_PASSWORD = "1234"
        private const val MISSING_ROLLING_PAPER_ID = "zZ9yY8xX7w"
        private val SHARE_TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{32}$")
        private const val UPDATED_TITLE = "개발팀 송년회"
        private const val UPDATED_DESCRIPTION = "한 해 고마웠어요"
        private val DELETED_AT: Instant = Instant.parse("2026-11-27T12:00:00.123456Z")
        private val EARLIER_DELETED_AT: LocalDateTime = LocalDateTime.of(2026, 11, 27, 11, 0)
    }

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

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
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 공유 링크를 재발급하면 새 공유 링크 토큰이 저장된다.")
    fun ownerShareTokenReissueTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        val previousShareToken = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"]

        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        assertAll(
            { assertTrue(SHARE_TOKEN_PATTERN.matches(input = shareToken)) },
            { assertNotEquals(previousShareToken, shareToken) },
            { assertEquals(shareToken, findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"]) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크를 재발급하면 이전 공유 링크로 조회할 때 RollingPaperTypeException이 발생한다.")
    fun previousShareTokenDetailTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        val previousShareToken = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"] as String
        rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = previousShareToken,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 재발급하면 이전 공유 링크로 포스트잇을 작성할 때 RollingPaperTypeException이 발생한다.")
    fun previousShareTokenPostItCreateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        val previousShareToken = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"] as String
        rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                command = RollingPaperSharedPostItCreateCommand(
                    shareToken = previousShareToken,
                    anonymous = false,
                    authorName = "민서",
                    content = "올해도 고마웠어",
                    colorCode = PINK,
                    displayStyle = NOTE,
                    textSize = L,
                    positionX = 120,
                    positionY = 80,
                    width = 220,
                    height = 140,
                    rotation = -5
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 재발급하면 새 공유 링크로 롤링 페이퍼를 조회할 수 있다.")
    fun reissuedShareTokenDetailTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
            shareToken = shareToken,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )
        assertEquals(ROLLING_PAPER_ID, rollingPaperDetail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공유 링크를 재발급하면 CommonException이 발생한다.")
    fun forbiddenShareTokenReissueTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        val previousShareToken = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"]

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.reissueRollingPaperShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(previousShareToken, findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"]) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 공유 링크를 재발급하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperShareTokenReissueTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.reissueRollingPaperShareToken(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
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

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 나가면 멤버에서 제외되고 작성한 포스트잇은 유지된다.")
    fun memberRollingPaperLeaveTest() {
        val rollingPaperSeq = insertGroupMembers()
        insertPostIt(
            postItId = MEMBER_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = MEMBER_USER_SEQ
        )

        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        assertAll(
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) },
            { assertFalse(findPostItDeleted(postItId = MEMBER_POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 나가면 CommonException이 발생한다.")
    fun ownerRollingPaperLeaveTest() {
        val rollingPaperSeq = insertGroupMembers()

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 나가면 CommonException이 발생한다.")
    fun nonMemberRollingPaperLeaveTest() {
        insertGroupMembers()

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 나간 멤버가 다시 나가면 CommonException이 발생한다.")
    fun leftMemberRollingPaperLeaveTest() {
        val rollingPaperSeq = insertGroupMembers()
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기에서 나가면 CommonException이 발생한다.")
    fun personalRollingPaperLeaveTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 멤버가 나가면 멤버에서 제외되고 작성한 포스트잇은 유지된다.")
    fun personalMemberRollingPaperLeaveTest() {
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        insertPostIt(
            postItId = MEMBER_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = MEMBER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        assertAll(
            { assertEquals(emptyList<Long>(), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) },
            { assertFalse(findPostItDeleted(postItId = MEMBER_POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기에서 나가면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperLeaveTest() {
        val rollingPaperSeq = insertGroupMembers()
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = EARLIER_DELETED_AT
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 멤버를 내보내면 멤버에서 제외되고 작성한 포스트잇은 유지된다.")
    fun ownerRollingPaperMemberRemoveTest() {
        val rollingPaperSeq = insertGroupMembers()
        insertPostIt(
            postItId = MEMBER_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = MEMBER_USER_SEQ
        )

        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            memberUserSeq = MEMBER_USER_SEQ
        )

        assertAll(
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) },
            { assertFalse(findPostItDeleted(postItId = MEMBER_POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 롤링 페이퍼를 조회하면 CommonException이 발생한다.")
    fun removedMemberRollingPaperDetailTest() {
        insertGroupMembers()
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            memberUserSeq = MEMBER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 포스트잇을 작성하면 CommonException이 발생한다.")
    fun removedMemberPostItCreateTest() {
        insertGroupMembers()
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            memberUserSeq = MEMBER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = RollingPaperPostItCreateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = "민서",
                    content = "올해도 고마웠어",
                    colorCode = PINK,
                    displayStyle = NOTE,
                    textSize = L,
                    positionX = 120,
                    positionY = 80,
                    width = 220,
                    height = 140,
                    rotation = -5
                )
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만들지 않은 사용자가 멤버를 내보내면 CommonException이 발생한다.")
    fun forbiddenRollingPaperMemberRemoveTest() {
        val rollingPaperSeq = insertGroupMembers()

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = MEMBER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 자신을 내보내면 CommonException이 발생한다.")
    fun ownerSelfRollingPaperMemberRemoveTest() {
        val rollingPaperSeq = insertGroupMembers()

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = OWNER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "멤버가 아닌 사용자를 내보내면 RollingPaperTypeException이 발생한다.")
    fun nonMemberRollingPaperMemberRemoveTest() {
        insertGroupMembers()

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = OTHER_USER_SEQ
            )
        }

        assertEquals(ROLLING_PAPER_MEMBER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 나간 멤버를 내보내면 RollingPaperTypeException이 발생한다.")
    fun leftMemberRollingPaperMemberRemoveTest() {
        val rollingPaperSeq = insertGroupMembers()
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = MEMBER_USER_SEQ
            )
        }

        assertEquals(ROLLING_PAPER_MEMBER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기의 멤버를 내보내면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperMemberRemoveTest() {
        val rollingPaperSeq = insertGroupMembers()
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = EARLIER_DELETED_AT
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = MEMBER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    private fun insertGroupMembers(): Long {
        val rollingPaperSeq = insertGroupRollingPaper()
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )
        return rollingPaperSeq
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

    @Test
    @DisplayName(value = "공유 링크 ShortURL을 발급하면 현재 공유 링크 토큰으로 이동하는 ShortURL을 응답한다.")
    fun shareLinkIssueTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        val shareToken = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)["share_token"]

        val shareLink = rollingPaperFacade.issueRollingPaperShareLink(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        val shortUrls = findShortUrlRows()
        assertAll(
            { assertEquals(shareToken, shareLink.shareToken) },
            { assertEquals(1, shortUrls.size) },
            { assertEquals("ROLLING_PAPER_SHARE", shortUrls.first()["target_type"]) },
            { assertEquals(shareToken, shortUrls.first()["target_token"]) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크를 재발급하면 새 토큰으로 이동하는 새 ShortURL을 응답한다.")
    fun shareLinkReissueTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        val previousShareLink = rollingPaperFacade.issueRollingPaperShareLink(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        val shareLink = rollingPaperFacade.reissueRollingPaperShareLink(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        assertAll(
            { assertNotEquals(previousShareLink.shareToken, shareLink.shareToken) },
            { assertNotEquals(previousShareLink.shortUrl, shareLink.shortUrl) },
            { assertEquals(2, findShortUrlRows().size) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공유 링크 ShortURL을 발급하면 CommonException이 발생한다.")
    fun forbiddenShareLinkIssueTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<CommonException> {
            rollingPaperFacade.issueRollingPaperShareLink(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(0, findShortUrlRows().size) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크로 함께 쓰기에 참여하면 멤버로 저장되고 롤링 페이퍼 Id를 응답한다.")
    fun shareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()

        val rollingPaperId = rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = null
            )
        )

        assertAll(
            { assertEquals(ROLLING_PAPER_ID, rollingPaperId) },
            { assertTrue(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 있는 함께 쓰기에 맞는 비밀번호로 참여하면 멤버로 저장되고 대기 중인 초대가 수락된다.")
    fun passwordShareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        updateRollingPaperPasswordHash(
            rollingPaperId = ROLLING_PAPER_ID,
            passwordHash = passwordEncoder.encode(JOIN_PASSWORD)!!
        )
        insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = OWNER_USER_SEQ,
            inviteeUserSeq = OTHER_USER_SEQ,
            status = PENDING.name
        )

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = JOIN_PASSWORD
            )
        )

        assertAll(
            { assertTrue(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(OTHER_USER_SEQ)) },
            {
                assertEquals(
                    ACCEPTED.name,
                    findRollingPaperInvitationStatus(
                        rollingPaperSeq = rollingPaperSeq,
                        inviteeUserSeq = OTHER_USER_SEQ
                    )
                )
            }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 있는 함께 쓰기에 틀린 비밀번호로 참여하면 RollingPaperTypeException이 발생한다.")
    fun wrongPasswordShareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        updateRollingPaperPasswordHash(
            rollingPaperId = ROLLING_PAPER_ID,
            passwordHash = passwordEncoder.encode(JOIN_PASSWORD)!!
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperJoinCommand(
                    shareToken = JOIN_SHARE_TOKEN,
                    password = "9999"
                )
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertFalse(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "공개를 중지한 함께 쓰기에 공유 링크로 참여하면 RollingPaperTypeException이 발생한다.")
    fun closedLinkShareLinkJoinTest() {
        insertJoinableGroupRollingPaper()
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperJoinCommand(
                    shareToken = JOIN_SHARE_TOKEN,
                    password = null
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 공유 링크로 참여하면 RollingPaperTypeException이 발생한다.")
    fun personalShareLinkJoinTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperJoinCommand(
                    shareToken = JOIN_SHARE_TOKEN,
                    password = null
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 멤버인 사용자가 공유 링크로 참여하면 멤버를 다시 저장하지 않고 롤링 페이퍼 Id를 응답한다.")
    fun memberShareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val rollingPaperId = rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = null
            )
        )

        assertAll(
            { assertEquals(ROLLING_PAPER_ID, rollingPaperId) },
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "나갔던 멤버가 공유 링크로 참여하면 기존 멤버가 다시 참여 상태로 변경된다.")
    fun leftMemberShareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = null
            )
        )

        assertEquals(1, findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).count { it == OTHER_USER_SEQ })
    }

    private fun insertJoinableGroupRollingPaper(): Long {
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        return rollingPaperSeq
    }
}
