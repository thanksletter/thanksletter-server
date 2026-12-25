package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.PersonalRollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperUpdateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_JOIN_LOCKED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_MISMATCH
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.shorturl.application.ShortUrlQueryUseCase
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.ACCEPTED
import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy.LOCK_DURATION
import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.OPEN
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.domain.shorturl.ShortUrlTargetType.ROLLING_PAPER_SHARE
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.RESTORABLE_DURATION
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperInvitationQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPasswordFailureCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPasswordFailureQueryRepository
import com.thanksletter.storage.rdb.core.shorturl.repository.ShortUrlQueryRepository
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 생성, 수정, 공유 링크 공개 상태 변경, 공유 링크 재발급, 공유 링크 참여, 삭제, 복구, 나가기, 멤버 내보내기 통합 테스트")
internal class RollingPaperCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val MEMBER_USER_SEQ = 3L
        private const val JOIN_PASSWORD = "1234"
        private const val WRONG_JOIN_PASSWORD = "9999"
        private const val MEMBER_LOCK_KEY_PREFIX = "lock:rolling-paper-member:"
        private const val CONCURRENT_REQUEST_COUNT = 5
        private const val CONCURRENT_ROUND_COUNT = 5
        private val JOINED_AT: Instant = Instant.parse("2026-12-21T12:00:00Z")
        private const val MISSING_ROLLING_PAPER_ID = "zZ9yY8xX7w"
        private val SHARE_TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{32}$")
        private const val TITLE = "생일"
        private const val PAGE_LIMIT = 10
        private const val UPDATED_TITLE = "개발팀 송년회"
        private const val UPDATED_DESCRIPTION = "한 해 고마웠어요"
        private val DELETED_AT: Instant = Instant.parse("2026-11-27T12:00:00.123456Z")
        private val EARLIER_DELETED_AT: Instant = Instant.parse("2026-11-27T11:00:00Z")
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

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @Autowired
    private lateinit var rollingPaperPostItQueryService: RollingPaperPostItQueryUseCase

    @Autowired
    private lateinit var rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase

    @Autowired
    private lateinit var rollingPaperInvitationQueryRepository: RollingPaperInvitationQueryRepository

    @Autowired
    private lateinit var shortUrlQueryService: ShortUrlQueryUseCase

    @Autowired
    private lateinit var shortUrlQueryRepository: ShortUrlQueryRepository

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서준"
        )
        insertUserSocialAccount(
            userSeq = MEMBER_USER_SEQ,
            nickname = "민서"
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼를 생성하면 생성자가 멤버로 저장된다.")
    fun groupRollingPaperCreateMemberTest() {
        val command = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = command)

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertEquals(GROUP, rollingPaper.paperType) },
            { assertNull(rollingPaper.passwordHash) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 설정한 함께 쓰기 롤링 페이퍼를 생성하면 비밀번호 해시가 저장된다.")
    fun groupRollingPaperPasswordHashTest() {
        val command = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = command)

        val passwordHash = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).passwordHash
        assertAll(
            { assertTrue(passwordHash != JOIN_PASSWORD) },
            { assertTrue(passwordEncoder.matches(JOIN_PASSWORD, passwordHash)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼는 여러 장 생성할 수 있다.")
    fun multipleGroupRollingPaperCreateTest() {
        val command = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        repeat(times = 3) {
            rollingPaperCommandService.createRollingPaper(command = command)
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val rollingPapers = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )
        assertEquals(3, rollingPapers.size)
    }

    @Test
    @DisplayName(value = "나에게 받기 롤링 페이퍼가 없으면 직접 생성할 수 있고 멤버는 저장하지 않는다.")
    fun personalRollingPaperCreateTest() {
        val command = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = command)

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertEquals(PERSONAL, rollingPaper.paperType) },
            { assertEquals(emptyList<Long>(), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기 롤링 페이퍼가 이미 있으면 RollingPaperTypeException이 발생한다.")
    fun duplicatePersonalRollingPaperCreateRejectionTest() {
        val personalRollingPaperCreateCommand = PersonalRollingPaperCreateCommand(userSeq = OWNER_USER_SEQ)
        rollingPaperCommandService.createPersonalRollingPaperIfAbsent(command = personalRollingPaperCreateCommand)

        val command = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.createRollingPaper(command = command)
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val rollingPapers = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )
        assertAll(
            { assertEquals(PERSONAL_ROLLING_PAPER_ALREADY_EXISTS, exception.codeAndMessage) },
            { assertEquals(1, rollingPapers.size) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 수정하면 제목, 설명, 배경이 변경된다.")
    fun ownerRollingPaperUpdateTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = createCommand(rollingPaperId = rollingPaperId)
        rollingPaperCommandService.updateRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertEquals(UPDATED_TITLE, rollingPaper.title) },
            { assertEquals(UPDATED_DESCRIPTION, rollingPaper.description) },
            { assertEquals(MINT, rollingPaper.backgroundColor) },
            { assertEquals(GRID, rollingPaper.backgroundPattern) }
        )
    }

    @Test
    @DisplayName(value = "모든 배경 무늬는 선택한 배경 색과 함께 저장된다.")
    fun backgroundPatternUpdateTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = createCommand(rollingPaperId = rollingPaperId)
        val savedBackgrounds = RollingPaperBackgroundPattern.entries.map {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command.copy(backgroundPattern = it)
            )
            val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
            rollingPaper.backgroundColor to rollingPaper.backgroundPattern
        }

        assertEquals(RollingPaperBackgroundPattern.entries.map { MINT to it }, savedBackgrounds)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 수정하면 CommonException이 발생한다.")
    fun forbiddenRollingPaperUpdateTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = createCommand(rollingPaperId = rollingPaperId)
        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CREAM, rollingPaper.backgroundColor) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼를 수정하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperUpdateTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = createCommand(rollingPaperId = rollingPaperId)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 수정하면 RollingPaperTypeException이 발생한다.")
    fun missingRollingPaperUpdateTest() {
        val command = createCommand(rollingPaperId = MISSING_ROLLING_PAPER_ID)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 공개를 중지하면 공유 링크가 공개 중지 상태로 저장된다.")
    fun ownerLinkCloseTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        assertTrue(rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).isLinkClosed())
    }

    @Test
    @DisplayName(value = "공개를 중지한 롤링 페이퍼를 다시 공개하면 같은 공유 링크가 공개 상태로 저장된다.")
    fun ownerLinkReopenTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperLinkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperLinkStatusUpdateCommand
        )
        val shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken

        val command = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = OPEN
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertFalse(rollingPaper.isLinkClosed()) },
            { assertEquals(shareToken, rollingPaper.shareToken) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공개를 중지하면 CommonException이 발생한다.")
    fun forbiddenLinkCloseTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.updateRollingPaperLinkStatus(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertFalse(rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).isLinkClosed()) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 공개를 중지하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperLinkCloseTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaperLinkStatus(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 공유 링크를 재발급하면 새 공유 링크 토큰이 저장된다.")
    fun ownerShareTokenReissueTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val previousShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken

        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        assertAll(
            { assertTrue(SHARE_TOKEN_PATTERN.matches(input = shareToken)) },
            { assertNotEquals(previousShareToken, shareToken) },
            { assertEquals(shareToken, rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크를 재발급하면 이전 공유 링크로 조회할 때 RollingPaperTypeException이 발생한다.")
    fun previousShareTokenDetailTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val previousShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken
        rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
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
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val previousShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken
        rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val command = createSharedPostItCreateCommand(shareToken = previousShareToken)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 재발급하면 새 공유 링크로 롤링 페이퍼를 조회할 수 있다.")
    fun reissuedShareTokenDetailTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
            shareToken = shareToken,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )
        assertEquals(rollingPaperId, rollingPaperDetail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공유 링크를 재발급하면 CommonException이 발생한다.")
    fun forbiddenShareTokenReissueTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val previousShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.reissueRollingPaperShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(previousShareToken, rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 공유 링크를 재발급하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperShareTokenReissueTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.reissueRollingPaperShareToken(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 삭제하면 삭제 시각이 마이크로초까지 저장되고 멤버는 그대로 남는다.")
    fun ownerGroupRollingPaperDeleteTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!

        val command = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertTrue(rollingPaper.deleted) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), rollingPaper.deletedAt) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기를 삭제하면 RollingPaperTypeException이 발생한다.")
    fun personalRollingPaperDeleteTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(PERSONAL_ROLLING_PAPER_UNDELETABLE, exception.codeAndMessage) },
            { assertFalse(rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만들지 않은 사용자가 삭제하면 CommonException이 발생한다.")
    fun forbiddenRollingPaperDeleteTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertFalse(rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "이미 삭제한 함께 쓰기를 다시 삭제해도 처음 삭제 시각이 유지된다.")
    fun alreadyDeletedRollingPaperDeleteTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = EARLIER_DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        assertEquals(LocalDateTime.ofInstant(EARLIER_DELETED_AT, UTC), rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId).deletedAt)
    }

    @Test
    @DisplayName(value = "삭제한 지 30초가 되는 시각에 복구하면 함께 쓰기가 복구된다.")
    fun rollingPaperRestoreTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = RollingPaperRestoreCommand(
            rollingPaperId = rollingPaperId,
            restoredAt = DELETED_AT.plus(RESTORABLE_DURATION)
        )
        rollingPaperCommandService.restoreRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertFalse(rollingPaper.deleted) },
            { assertNull(rollingPaper.deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "나노초까지 있는 시각으로 삭제하고 정확히 30초 뒤에 복구해도 함께 쓰기가 복구된다.")
    fun nanosecondDeletedAtRollingPaperRestoreTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val deletedAt = DELETED_AT.plusNanos(100)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = deletedAt
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val rollingPaperRestoreCommand = RollingPaperRestoreCommand(
            rollingPaperId = rollingPaperId,
            restoredAt = deletedAt.plus(RESTORABLE_DURATION)
        )
        rollingPaperCommandService.restoreRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperRestoreCommand
        )

        assertFalse(rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId).deleted)
    }

    @Test
    @DisplayName(value = "삭제한 지 30초가 지나서 복구하면 RollingPaperTypeException이 발생한다.")
    fun expiredRollingPaperRestoreTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = RollingPaperRestoreCommand(
            rollingPaperId = rollingPaperId,
            restoredAt = DELETED_AT.plus(RESTORABLE_DURATION).plusNanos(1_000)
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_RESTORE_EXPIRED, exception.codeAndMessage) },
            { assertTrue(rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기를 만들지 않은 사용자가 복구하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperOtherUserRestoreTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = RollingPaperRestoreCommand(
            rollingPaperId = rollingPaperId,
            restoredAt = DELETED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "삭제되지 않은 함께 쓰기를 복구하면 변경되지 않는다.")
    fun notDeletedRollingPaperRestoreTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = RollingPaperRestoreCommand(
            rollingPaperId = rollingPaperId,
            restoredAt = DELETED_AT
        )
        rollingPaperCommandService.restoreRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertFalse(rollingPaper.deleted) },
            { assertNull(rollingPaper.deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 나가면 멤버에서 제외되고 작성한 포스트잇은 유지된다.")
    fun memberRollingPaperLeaveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!
        val command = createPostItCreateCommand(rollingPaperId = rollingPaperId)
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = command
        )

        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        assertAll(
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) },
            { assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 나가면 CommonException이 발생한다.")
    fun ownerRollingPaperLeaveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 나가면 CommonException이 발생한다.")
    fun nonMemberRollingPaperLeaveTest() {
        val rollingPaperId = createGroupWithMember()

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 나간 멤버가 다시 나가면 CommonException이 발생한다.")
    fun leftMemberRollingPaperLeaveTest() {
        val rollingPaperId = createGroupWithMember()
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기에서 나가면 CommonException이 발생한다.")
    fun personalRollingPaperLeaveTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 멤버가 나가면 멤버에서 제외되고 작성한 포스트잇은 유지된다.")
    fun personalMemberRollingPaperLeaveTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        val command = createSharedPostItCreateCommand(shareToken = shareToken)
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        assertAll(
            { assertEquals(emptyList<Long>(), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) },
            { assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기에서 나가면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperLeaveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = EARLIER_DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 멤버를 내보내면 멤버에서 제외되고 작성한 포스트잇은 유지된다.")
    fun ownerRollingPaperMemberRemoveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!
        val command = createPostItCreateCommand(rollingPaperId = rollingPaperId)
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = command
        )

        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = MEMBER_USER_SEQ
        )

        assertAll(
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) },
            { assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 롤링 페이퍼를 조회하면 CommonException이 발생한다.")
    fun removedMemberRollingPaperDetailTest() {
        val rollingPaperId = createGroupWithMember()
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = MEMBER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 포스트잇을 작성하면 CommonException이 발생한다.")
    fun removedMemberPostItCreateTest() {
        val rollingPaperId = createGroupWithMember()
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = MEMBER_USER_SEQ
        )

        val command = createPostItCreateCommand(rollingPaperId = rollingPaperId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만들지 않은 사용자가 멤버를 내보내면 CommonException이 발생한다.")
    fun forbiddenRollingPaperMemberRemoveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                memberUserSeq = MEMBER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 자신을 내보내면 CommonException이 발생한다.")
    fun ownerSelfRollingPaperMemberRemoveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                memberUserSeq = OWNER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "멤버가 아닌 사용자를 내보내면 RollingPaperTypeException이 발생한다.")
    fun nonMemberRollingPaperMemberRemoveTest() {
        val rollingPaperId = createGroupWithMember()

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                memberUserSeq = OTHER_USER_SEQ
            )
        }

        assertEquals(ROLLING_PAPER_MEMBER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 나간 멤버를 내보내면 RollingPaperTypeException이 발생한다.")
    fun leftMemberRollingPaperMemberRemoveTest() {
        val rollingPaperId = createGroupWithMember()
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                memberUserSeq = MEMBER_USER_SEQ
            )
        }

        assertEquals(ROLLING_PAPER_MEMBER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기의 멤버를 내보내면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperMemberRemoveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = EARLIER_DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                memberUserSeq = MEMBER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크 ShortURL을 발급하면 현재 공유 링크 토큰으로 이동하는 ShortURL을 응답한다.")
    fun shareLinkIssueTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken

        val shareLink = rollingPaperFacade.issueRollingPaperShareLink(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val redirectUrl = shortUrlQueryService.findRedirectUrlByCode(code = shareLink.shortUrl.substringAfterLast(delimiter = "/"))
        assertAll(
            { assertEquals(shareToken, shareLink.shareToken) },
            { assertTrue(redirectUrl.endsWith(suffix = shareToken)) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크를 재발급하면 새 토큰으로 이동하는 새 ShortURL을 응답한다.")
    fun shareLinkReissueTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val previousShareLink = rollingPaperFacade.issueRollingPaperShareLink(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val shareLink = rollingPaperFacade.reissueRollingPaperShareLink(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val previousRedirectUrl = shortUrlQueryService.findRedirectUrlByCode(code = previousShareLink.shortUrl.substringAfterLast(delimiter = "/"))
        val redirectUrl = shortUrlQueryService.findRedirectUrlByCode(code = shareLink.shortUrl.substringAfterLast(delimiter = "/"))
        assertAll(
            { assertNotEquals(previousShareLink.shareToken, shareLink.shareToken) },
            { assertNotEquals(previousShareLink.shortUrl, shareLink.shortUrl) },
            { assertTrue(previousRedirectUrl.endsWith(suffix = previousShareLink.shareToken)) },
            { assertTrue(redirectUrl.endsWith(suffix = shareLink.shareToken)) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공유 링크 ShortURL을 발급하면 CommonException이 발생한다.")
    fun forbiddenShareLinkIssueTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken

        val exception = assertThrows<CommonException> {
            rollingPaperFacade.issueRollingPaperShareLink(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNull(shortUrlQueryRepository.findByTargetTypeAndTargetToken(targetType = ROLLING_PAPER_SHARE, targetToken = shareToken)) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크로 함께 쓰기에 참여하면 멤버로 저장되고 롤링 페이퍼 Id를 응답한다.")
    fun shareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken

        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        val joinedRollingPaperId = rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertAll(
            { assertEquals(rollingPaperId, joinedRollingPaperId) },
            { assertTrue(rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }.contains(OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 있는 함께 쓰기에 맞는 비밀번호로 참여하면 멤버로 저장되고 대기 중인 초대가 수락된다.")
    fun passwordShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        val rollingPaperInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = OTHER_USER_SEQ
        )
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperInvitationCreateCommand
        )

        val command = createJoinCommand(
            shareToken = shareToken,
            password = JOIN_PASSWORD,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertAll(
            { assertTrue(rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }.contains(OTHER_USER_SEQ)) },
            { assertEquals(ACCEPTED, rollingPaperInvitationQueryRepository.findByRollingPaperSeqAndInviteeUserSeq(rollingPaperSeq = rollingPaperSeq, inviteeUserSeq = OTHER_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 있는 함께 쓰기에 틀린 비밀번호로 참여하면 RollingPaperTypeException이 발생한다.")
    fun wrongPasswordShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken

        val command = createJoinCommand(
            shareToken = shareToken,
            password = WRONG_JOIN_PASSWORD,
            joinedAt = JOINED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertFalse(rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }.contains(OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "만든 사용자와 친구를 삭제한 사이면 공유 링크로 함께 쓰기에 참여할 때 RollingPaperTypeException이 발생한다.")
    fun deletedFriendShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = OTHER_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = friendDeleteCommand
        )

        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertFalse(rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }.contains(OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "공개를 중지한 함께 쓰기에 공유 링크로 참여하면 RollingPaperTypeException이 발생한다.")
    fun closedLinkShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken
        val rollingPaperLinkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperLinkStatusUpdateCommand
        )

        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 공유 링크로 참여하면 RollingPaperTypeException이 발생한다.")
    fun personalShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken

        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 멤버인 사용자가 공유 링크로 참여하면 멤버를 다시 저장하지 않고 롤링 페이퍼 Id를 응답한다.")
    fun memberShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        val rollingPaperLinkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperLinkStatusUpdateCommand
        )

        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        val joinedRollingPaperId = rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertAll(
            { assertEquals(rollingPaperId, joinedRollingPaperId) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "나갔던 멤버가 공유 링크로 참여하면 기존 멤버가 다시 참여 상태로 변경된다.")
    fun leftMemberShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertEquals(1, rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }.count { it == OTHER_USER_SEQ })
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 공유 링크로 다시 참여하면 CommonException이 발생하고 멤버로 변경되지 않는다.")
    fun removedMemberShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = OTHER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "스스로 나간 멤버는 공유 링크로 다시 참여할 수 있다.")
    fun leaveAndShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertEquals(listOf(OWNER_USER_SEQ, OTHER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq })
    }

    @Test
    @DisplayName(value = "나가기와 내보내기를 동시에 요청해도 내보내기에 성공하면 내보낸 상태로 저장된다.")
    fun concurrentLeaveAndRemoveTest() {
        val rollingPaperId = createGroupWithMember()
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!

        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    rollingPaperCommandService.leaveRollingPaper(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        rollingPaperId = rollingPaperId
                    )
                },
                {
                    rollingPaperCommandService.removeRollingPaperMember(
                        tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                        rollingPaperId = rollingPaperId,
                        memberUserSeq = MEMBER_USER_SEQ
                    )
                }
            )
        )

        val removedByOwner = rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )!!.removedByOwner
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertEquals(results[1].isSuccess, removedByOwner) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기에서 내보낸 멤버는 공유 링크로 포스트잇을 작성하면 다시 멤버가 된다.")
    fun removedPersonalMemberSharedPostItCreateTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        val command = createSharedPostItCreateCommand(shareToken = shareToken)
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = OTHER_USER_SEQ
        )
        val removedByOwner = rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )!!.removedByOwner

        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertAll(
            { assertFalse(removedByOwner) },
            { assertEquals(listOf(OTHER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 3번 틀리면 3번째까지 ROLLING_PAPER_PASSWORD_MISMATCH 예외가 발생하고 30분 동안 잠그며 틀린 횟수를 0으로 초기화한다.")
    fun thirdWrongPasswordLockTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!

        val codes = (1..MAX_FAILED_ATTEMPTS).map {
            joinWithWrongPasswordAndFindCode(
                rollingPaperId = rollingPaperId,
                userSeq = OTHER_USER_SEQ
            )
        }

        val lockedUntil = rollingPaperPasswordFailureQueryRepository.findLockedUntilByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        val failure = findRollingPaperPasswordFailureRows(rollingPaperSeq = rollingPaperSeq).single()
        val expectedLockedUntil = LocalDateTime.ofInstant(JOINED_AT.plus(LOCK_DURATION), UTC)
        assertAll(
            { assertEquals(List(MAX_FAILED_ATTEMPTS) { ROLLING_PAPER_PASSWORD_MISMATCH }, codes) },
            { assertEquals(0, failure["failed_attempt_count"]) },
            { assertEquals(expectedLockedUntil, lockedUntil) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 틀려 잠긴 사용자가 30분 안에 맞는 비밀번호로 참여하면 ROLLING_PAPER_JOIN_LOCKED 예외가 발생한다.")
    fun lockedShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        repeat(times = MAX_FAILED_ATTEMPTS) {
            joinWithWrongPasswordAndFindCode(
                rollingPaperId = rollingPaperId,
                userSeq = OTHER_USER_SEQ
            )
        }

        val command = createJoinCommand(
            shareToken = shareToken,
            password = JOIN_PASSWORD,
            joinedAt = JOINED_AT.plus(LOCK_DURATION).minusSeconds(1)
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_JOIN_LOCKED, exception.codeAndMessage) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "잠금 시간이 지나면 맞는 비밀번호로 참여할 수 있다.")
    fun unlockedShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        repeat(times = MAX_FAILED_ATTEMPTS) {
            joinWithWrongPasswordAndFindCode(
                rollingPaperId = rollingPaperId,
                userSeq = OTHER_USER_SEQ
            )
        }

        val command = createJoinCommand(
            shareToken = shareToken,
            password = JOIN_PASSWORD,
            joinedAt = JOINED_AT.plus(LOCK_DURATION)
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertEquals(listOf(OWNER_USER_SEQ, OTHER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq })
    }

    @Test
    @DisplayName(value = "한 사용자가 잠겨도 다른 사용자는 맞는 비밀번호로 참여할 수 있다.")
    fun otherUserLockedShareLinkJoinTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        repeat(times = MAX_FAILED_ATTEMPTS) {
            joinWithWrongPasswordAndFindCode(
                rollingPaperId = rollingPaperId,
                userSeq = MEMBER_USER_SEQ
            )
        }

        val command = createJoinCommand(
            shareToken = shareToken,
            password = JOIN_PASSWORD,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertEquals(listOf(OWNER_USER_SEQ, OTHER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq })
    }

    @Test
    @DisplayName(value = "비밀번호를 2번 틀린 뒤 맞는 비밀번호로 참여하면 틀린 횟수를 0으로 초기화한다.")
    fun passwordFailureResetTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        repeat(times = MAX_FAILED_ATTEMPTS - 1) {
            joinWithWrongPasswordAndFindCode(
                rollingPaperId = rollingPaperId,
                userSeq = OTHER_USER_SEQ
            )
        }
        val failedAttemptCount = findRollingPaperPasswordFailureRows(rollingPaperSeq = rollingPaperSeq).single()["failed_attempt_count"]

        val command = createJoinCommand(
            shareToken = shareToken,
            password = JOIN_PASSWORD,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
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
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken

        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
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
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken

        val command = createJoinCommand(
            shareToken = shareToken,
            password = WRONG_JOIN_PASSWORD,
            joinedAt = JOINED_AT
        )
        val results = (1..CONCURRENT_ROUND_COUNT).flatMap {
            ConcurrencyExecutor.run(
                tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                    {
                        rollingPaperFacade.joinRollingPaperByShareToken(
                            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                            command = command
                        )
                    }
                }
            )
        }

        val exceptions = results.map { it.exceptionOrNull() }
        val mismatchCount = exceptions.count { it is RollingPaperTypeException && it.codeAndMessage == ROLLING_PAPER_PASSWORD_MISMATCH }
        val lockedUntil = rollingPaperPasswordFailureQueryRepository.findLockedUntilByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        assertAll(
            { assertEquals(MAX_FAILED_ATTEMPTS, mismatchCount) },
            { assertTrue(exceptions.all { it is RollingPaperTypeException || it is LockTypeException }) },
            { assertEquals(LocalDateTime.ofInstant(JOINED_AT.plus(LOCK_DURATION), UTC), lockedUntil) }
        )
    }

    @Test
    @DisplayName(value = "같은 함께 쓰기의 참여 요청을 처리하는 동안 재발급한 공유 링크로 참여하면 LockTypeException이 발생한다.")
    fun reissuedShareLinkJoinLockTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val lock = redissonClient.getLock("$MEMBER_LOCK_KEY_PREFIX$rollingPaperId:$OTHER_USER_SEQ")
        lock.lock()

        val result = try {
            val command = createJoinCommand(
                shareToken = shareToken,
                password = JOIN_PASSWORD,
                joinedAt = JOINED_AT
            )
            CompletableFuture.supplyAsync {
                runCatching {
                    rollingPaperFacade.joinRollingPaperByShareToken(
                        tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                        command = command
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
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = JOIN_PASSWORD
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).seq!!

        val lockedAttemptCount = transactionTemplate.execute {
            rollingPaperPasswordFailureQueryRepository.findLockedUntilByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = OTHER_USER_SEQ
            )
            CompletableFuture.runAsync {
                repeat(times = MAX_FAILED_ATTEMPTS) {
                    joinWithWrongPasswordAndFindCode(
                        rollingPaperId = rollingPaperId,
                        userSeq = OTHER_USER_SEQ
                    )
                }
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
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val shareToken = rollingPaper.shareToken
        val command = createJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val rejoinedCount = transactionTemplate.execute {
            rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = OTHER_USER_SEQ
            )
            CompletableFuture.runAsync {
                transactionTemplate.executeWithoutResult {
                    rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
                        rollingPaperSeq = rollingPaperSeq,
                        userSeq = OTHER_USER_SEQ
                    )!!.removeByOwner()
                }
            }.get()
            rollingPaperMemberCommandRepository.rejoinLeftMemberByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = OTHER_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(0L, rejoinedCount) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    private fun createGroupWithMember(): String {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperJoinCommand = createJoinCommand(
            shareToken = rollingPaper.shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        return rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
    }

    private fun joinWithWrongPasswordAndFindCode(
        rollingPaperId: String,
        userSeq: Long
    ): CodeAndMessage {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val command = createJoinCommand(
            shareToken = rollingPaper.shareToken,
            password = WRONG_JOIN_PASSWORD,
            joinedAt = JOINED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = userSeq),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }
        return exception.codeAndMessage
    }

    private fun createRollingPaperCreateCommand(
        paperType: RollingPaperType,
        password: String?
    ): RollingPaperCreateCommand {
        return RollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = paperType,
            title = TITLE,
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = password
        )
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

    private fun createJoinCommand(
        shareToken: String,
        password: String?,
        joinedAt: Instant
    ): RollingPaperJoinCommand {
        return RollingPaperJoinCommand(
            shareToken = shareToken,
            password = password,
            joinedAt = joinedAt
        )
    }

    private fun createPostItCreateCommand(rollingPaperId: String): RollingPaperPostItCreateCommand {
        return RollingPaperPostItCreateCommand(
            rollingPaperId = rollingPaperId,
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
    }

    private fun createSharedPostItCreateCommand(shareToken: String): RollingPaperSharedPostItCreateCommand {
        return RollingPaperSharedPostItCreateCommand(
            shareToken = shareToken,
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
    }
}
