package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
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
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_JOIN_LOCKED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_MISMATCH
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.ACCEPTED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy.LOCK_DURATION
import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.OPEN
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.RESTORABLE_DURATION
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPasswordFailureCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPasswordFailureQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.transaction.support.TransactionTemplate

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
        private const val WRONG_JOIN_PASSWORD = "9999"
        private const val JOIN_LOCK_KEY_PREFIX = "lock:rolling-paper-join:"
        private const val CONCURRENT_REQUEST_COUNT = 5
        private const val CONCURRENT_ROUND_COUNT = 5
        private val JOINED_AT: Instant = Instant.parse("2026-12-21T12:00:00Z")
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

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository

    @Autowired
    private lateinit var rollingPaperMemberCommandRepository: RollingPaperMemberCommandRepository

    @Autowired
    private lateinit var rollingPaperPasswordFailureQueryRepository: RollingPaperPasswordFailureQueryRepository

    @Autowired
    private lateinit var rollingPaperPasswordFailureCommandRepository: RollingPaperPasswordFailureCommandRepository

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
    @DisplayName(value = "모든 배경 무늬는 선택한 배경 색과 함께 저장된다.")
    fun backgroundPatternUpdateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val savedBackgrounds = RollingPaperBackgroundPattern.entries.map {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createCommand(rollingPaperId = ROLLING_PAPER_ID).copy(backgroundPattern = it)
            )
            val rollingPaper = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)
            rollingPaper["background_color"] to rollingPaper["background_pattern"]
        }

        assertEquals(RollingPaperBackgroundPattern.entries.map { MINT.name to it.name }, savedBackgrounds)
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
    @DisplayName(value = "삭제한 지 30초가 되는 시각에 복구하면 함께 쓰기가 복구된다.")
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
    @DisplayName(value = "나노초까지 있는 시각으로 삭제하고 정확히 30초 뒤에 복구해도 함께 쓰기가 복구된다.")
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
    @DisplayName(value = "삭제한 지 30초가 지나서 복구하면 RollingPaperTypeException이 발생한다.")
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
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = null,
                joinedAt = JOINED_AT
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
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = JOIN_PASSWORD,
                joinedAt = JOINED_AT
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
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = RollingPaperJoinCommand(
                    shareToken = JOIN_SHARE_TOKEN,
                    password = WRONG_JOIN_PASSWORD,
                    joinedAt = JOINED_AT
                )
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertFalse(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "만든 사용자와 친구를 삭제한 사이면 공유 링크로 함께 쓰기에 참여할 때 RollingPaperTypeException이 발생한다.")
    fun deletedFriendShareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        insertFriends(
            source = OWNER_USER_SEQ,
            target = OTHER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = RollingPaperJoinCommand(
                    shareToken = JOIN_SHARE_TOKEN,
                    password = null,
                    joinedAt = JOINED_AT
                )
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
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
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = RollingPaperJoinCommand(
                    shareToken = JOIN_SHARE_TOKEN,
                    password = null,
                    joinedAt = JOINED_AT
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
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = RollingPaperJoinCommand(
                    shareToken = JOIN_SHARE_TOKEN,
                    password = null,
                    joinedAt = JOINED_AT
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
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = null,
                joinedAt = JOINED_AT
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
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = RollingPaperJoinCommand(
                shareToken = JOIN_SHARE_TOKEN,
                password = null,
                joinedAt = JOINED_AT
            )
        )

        assertEquals(1, findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).count { it == OTHER_USER_SEQ })
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 공유 링크로 다시 참여하면 CommonException이 발생하고 멤버로 변경되지 않는다.")
    fun removedMemberShareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            memberUserSeq = OTHER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = createJoinCommand(
                    password = null,
                    joinedAt = JOINED_AT
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "스스로 나간 멤버는 공유 링크로 다시 참여할 수 있다.")
    fun leaveAndShareLinkJoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = createJoinCommand(
                password = null,
                joinedAt = JOINED_AT
            )
        )

        assertEquals(listOf(OWNER_USER_SEQ, OTHER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq))
    }

    @Test
    @DisplayName(value = "나가기와 내보내기를 동시에 요청해도 내보내기에 성공하면 내보낸 상태로 저장된다.")
    fun concurrentLeaveAndRemoveTest() {
        val rollingPaperSeq = insertGroupMembers()

        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    rollingPaperCommandService.leaveRollingPaper(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        rollingPaperId = ROLLING_PAPER_ID
                    )
                },
                {
                    rollingPaperCommandService.removeRollingPaperMember(
                        tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                        rollingPaperId = ROLLING_PAPER_ID,
                        memberUserSeq = MEMBER_USER_SEQ
                    )
                }
            )
        )

        val removedByOwner = findRollingPaperMemberRemovedByOwner(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertEquals(results[1].isSuccess, removedByOwner) },
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기에서 내보낸 멤버는 공유 링크로 포스트잇을 작성하면 다시 멤버가 된다.")
    fun removedPersonalMemberSharedPostItCreateTest() {
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            memberUserSeq = OTHER_USER_SEQ
        )
        val removedByOwner = findRollingPaperMemberRemovedByOwner(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )

        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = RollingPaperSharedPostItCreateCommand(
                shareToken = JOIN_SHARE_TOKEN,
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

        assertAll(
            { assertFalse(removedByOwner) },
            { assertEquals(listOf(OTHER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 3번 틀리면 3번째까지 ROLLING_PAPER_PASSWORD_MISMATCH 예외가 발생하고 30분 동안 잠그며 틀린 횟수를 0으로 초기화한다.")
    fun thirdWrongPasswordLockTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()

        val codes = (1..MAX_FAILED_ATTEMPTS).map { joinWithWrongPasswordAndFindCode(userSeq = OTHER_USER_SEQ) }

        val failure = findRollingPaperPasswordFailureRows(rollingPaperSeq = rollingPaperSeq).single()
        val expectedLockedUntil = LocalDateTime.ofInstant(JOINED_AT.plus(LOCK_DURATION), UTC)
        assertAll(
            { assertEquals(List(MAX_FAILED_ATTEMPTS) { ROLLING_PAPER_PASSWORD_MISMATCH }, codes) },
            { assertEquals(OTHER_USER_SEQ, failure["user_seq"]) },
            { assertEquals(0, failure["failed_attempt_count"]) },
            { assertEquals(expectedLockedUntil, failure["locked_until"]) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 틀려 잠긴 사용자가 30분 안에 맞는 비밀번호로 참여하면 ROLLING_PAPER_JOIN_LOCKED 예외가 발생한다.")
    fun lockedShareLinkJoinTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()
        repeat(times = MAX_FAILED_ATTEMPTS) { joinWithWrongPasswordAndFindCode(userSeq = OTHER_USER_SEQ) }

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = createJoinCommand(
                    password = JOIN_PASSWORD,
                    joinedAt = JOINED_AT.plus(LOCK_DURATION).minusSeconds(1)
                )
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_JOIN_LOCKED, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "잠금 시간이 지나면 맞는 비밀번호로 참여할 수 있다.")
    fun unlockedShareLinkJoinTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()
        repeat(times = MAX_FAILED_ATTEMPTS) { joinWithWrongPasswordAndFindCode(userSeq = OTHER_USER_SEQ) }

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = createJoinCommand(
                password = JOIN_PASSWORD,
                joinedAt = JOINED_AT.plus(LOCK_DURATION)
            )
        )

        assertEquals(listOf(OWNER_USER_SEQ, OTHER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq))
    }

    @Test
    @DisplayName(value = "한 사용자가 잠겨도 다른 사용자는 맞는 비밀번호로 참여할 수 있다.")
    fun otherUserLockedShareLinkJoinTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()
        repeat(times = MAX_FAILED_ATTEMPTS) { joinWithWrongPasswordAndFindCode(userSeq = MEMBER_USER_SEQ) }

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = createJoinCommand(
                password = JOIN_PASSWORD,
                joinedAt = JOINED_AT
            )
        )

        assertEquals(listOf(OWNER_USER_SEQ, OTHER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq))
    }

    @Test
    @DisplayName(value = "비밀번호를 2번 틀린 뒤 맞는 비밀번호로 참여하면 틀린 횟수를 0으로 초기화한다.")
    fun passwordFailureResetTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()
        repeat(times = MAX_FAILED_ATTEMPTS - 1) { joinWithWrongPasswordAndFindCode(userSeq = OTHER_USER_SEQ) }
        val failedAttemptCount = findRollingPaperPasswordFailureRows(rollingPaperSeq = rollingPaperSeq).single()["failed_attempt_count"]

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            invitationSeq = null,
            command = createJoinCommand(
                password = JOIN_PASSWORD,
                joinedAt = JOINED_AT
            )
        )

        val failure = findRollingPaperPasswordFailureRows(rollingPaperSeq = rollingPaperSeq).single()
        assertAll(
            { assertEquals(MAX_FAILED_ATTEMPTS - 1, failedAttemptCount) },
            { assertEquals(0, failure["failed_attempt_count"]) },
            { assertNull(failure["locked_until"]) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 입력하지 않고 참여하면 ROLLING_PAPER_PASSWORD_MISMATCH 예외가 발생하고 틀린 횟수를 올리지 않는다.")
    fun missingPasswordShareLinkJoinTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = createJoinCommand(
                    password = null,
                    joinedAt = JOINED_AT
                )
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertTrue(findRollingPaperPasswordFailureRows(rollingPaperSeq = rollingPaperSeq).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "틀린 비밀번호로 동시에 여러 번 참여해도 3번까지만 비밀번호를 확인한다.")
    fun concurrentWrongPasswordLockTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()

        val results = (1..CONCURRENT_ROUND_COUNT).flatMap {
            ConcurrencyExecutor.run(
                tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                    {
                        rollingPaperFacade.joinRollingPaperByShareToken(
                            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                            command = createJoinCommand(
                                password = WRONG_JOIN_PASSWORD,
                                joinedAt = JOINED_AT
                            )
                        )
                    }
                }
            )
        }

        val exceptions = results.map { it.exceptionOrNull() }
        val mismatchCount = exceptions.count { it is RollingPaperTypeException && it.codeAndMessage == ROLLING_PAPER_PASSWORD_MISMATCH }
        val failure = findRollingPaperPasswordFailureRows(rollingPaperSeq = rollingPaperSeq).single()
        assertAll(
            { assertEquals(MAX_FAILED_ATTEMPTS, mismatchCount) },
            { assertTrue(exceptions.all { it is RollingPaperTypeException || it is LockTypeException }) },
            { assertEquals(LocalDateTime.ofInstant(JOINED_AT.plus(LOCK_DURATION), UTC), failure["locked_until"]) }
        )
    }

    @Test
    @DisplayName(value = "같은 함께 쓰기의 참여 요청을 처리하는 동안 재발급한 공유 링크로 참여하면 LockTypeException이 발생한다.")
    fun reissuedShareLinkJoinLockTest() {
        insertPasswordGroupRollingPaper()
        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        val lock = redissonClient.getLock("$JOIN_LOCK_KEY_PREFIX$OTHER_USER_SEQ:$ROLLING_PAPER_ID")
        lock.lock()

        val result = try {
            CompletableFuture.supplyAsync {
                runCatching {
                    rollingPaperFacade.joinRollingPaperByShareToken(
                        tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                        command = createJoinCommand(
                            password = JOIN_PASSWORD,
                            joinedAt = JOINED_AT
                        ).copy(shareToken = shareToken)
                    )
                }
            }.get()
        } finally {
            lock.unlock()
        }

        assertTrue(result.exceptionOrNull() is LockTypeException)
    }

    @Test
    @DisplayName(value = "다른 요청이 커밋한 참여 잠금은 같은 트랜잭션에서 먼저 조회한 뒤에도 최신 값으로 확인한다.")
    fun committedJoinLockCheckTest() {
        val rollingPaperSeq = insertPasswordGroupRollingPaper()

        val lockedAttemptCount = transactionTemplate.execute {
            rollingPaperPasswordFailureQueryRepository.findLockedUntilByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = OTHER_USER_SEQ
            )
            CompletableFuture.runAsync {
                repeat(times = MAX_FAILED_ATTEMPTS) { joinWithWrongPasswordAndFindCode(userSeq = OTHER_USER_SEQ) }
            }.get()
            rollingPaperPasswordFailureCommandRepository.updateLockedAttemptAtByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = OTHER_USER_SEQ,
                attemptedAt = LocalDateTime.ofInstant(JOINED_AT, UTC)
            )
        }

        assertEquals(1L, lockedAttemptCount)
    }

    @Test
    @DisplayName(value = "다른 요청이 멤버를 내보낸 뒤에는 먼저 조회한 나간 멤버 정보로 다시 참여할 수 없다.")
    fun committedRemoveRejoinTest() {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID
        )

        val rejoinedCount = transactionTemplate.execute {
            rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = OTHER_USER_SEQ
            )
            CompletableFuture.runAsync {
                updateRollingPaperMemberRemovedByOwner(
                    rollingPaperSeq = rollingPaperSeq,
                    userSeq = OTHER_USER_SEQ
                )
            }.get()
            rollingPaperMemberCommandRepository.rejoinLeftMemberByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = OTHER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(0L, rejoinedCount) },
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    private fun joinWithWrongPasswordAndFindCode(userSeq: Long): CodeAndMessage {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = userSeq),
                rollingPaperId = ROLLING_PAPER_ID,
                invitationSeq = null,
                command = createJoinCommand(
                    password = WRONG_JOIN_PASSWORD,
                    joinedAt = JOINED_AT
                )
            )
        }
        return exception.codeAndMessage
    }

    private fun createJoinCommand(
        password: String?,
        joinedAt: Instant
    ): RollingPaperJoinCommand {
        return RollingPaperJoinCommand(
            shareToken = JOIN_SHARE_TOKEN,
            password = password,
            joinedAt = joinedAt
        )
    }

    private fun insertPasswordGroupRollingPaper(): Long {
        val rollingPaperSeq = insertJoinableGroupRollingPaper()
        updateRollingPaperPasswordHash(
            rollingPaperId = ROLLING_PAPER_ID,
            passwordHash = passwordEncoder.encode(JOIN_PASSWORD)!!
        )
        return rollingPaperSeq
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
