package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItLayoutUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItReportCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_ALREADY_REPORTED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperPostIt.Companion.RESTORABLE_DURATION
import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportReason.ABUSE
import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportStatus.RECEIVED
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.BLUE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.TEXT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.S
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 포스트잇 작성, 수정, 삭제, 복구, 신고 통합 테스트")
internal class RollingPaperPostItCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val AUTHOR_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val POST_IT_ID = "aB3xK9pQ2m"
        private const val MISSING_POST_IT_ID = "zZ9yY8xX7w"
        private const val CONCURRENT_REQUEST_COUNT = 5
        private val JOINED_AT: Instant = Instant.parse("2026-11-23T11:00:00Z")
        private val DELETED_AT: Instant = Instant.parse("2026-11-23T12:00:00.123456Z")
        private const val OWNER_NICKNAME = "가람"
        private const val NICKNAME = "지민"
        private const val INPUT_AUTHOR_NAME = "민서"
        private const val CONTENT = "올해도 고마웠어"
        private const val UPDATED_CONTENT = "내년에도 잘 부탁해"
        private const val REPORT_DETAIL = "욕설이 포함되어 있습니다."
        private val POST_IT_ID_PATTERN = Regex(pattern = "^[A-Za-z0-9]{10}$")
        private const val ROLLING_PAPER_LOCK_KEY_PREFIX = "lock:rolling-paper:"
        private const val LOCK_HOLD_MILLIS = 500L
        private const val LOCK_WAIT_SECONDS = 5L
    }

    @Autowired
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @Autowired
    private lateinit var rollingPaperPostItQueryService: RollingPaperPostItQueryUseCase

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var rollingPaperPostItCommandRepository: RollingPaperPostItCommandRepository

    @Autowired
    private lateinit var rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository

    @Autowired
    private lateinit var rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    private lateinit var rollingPaperId: String
    private lateinit var shareToken: String
    private var rollingPaperSeq = 0L
    private lateinit var groupRollingPaperId: String
    private lateinit var groupShareToken: String

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = OWNER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = AUTHOR_USER_SEQ,
            nickname = NICKNAME
        )
        val personalRollingPaperCreateCommand = createRollingPaperCreateCommand(paperType = PERSONAL)
        rollingPaperId = rollingPaperCommandService.createRollingPaper(command = personalRollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        shareToken = rollingPaper.shareToken
        rollingPaperSeq = rollingPaper.seq!!
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(paperType = GROUP)
        groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
    }

    @Test
    @DisplayName(value = "이름을 입력하지 않고 포스트잇을 작성하면 카카오 닉네임이 작성자 이름으로 저장된다.")
    fun nicknamePostItCreateTest() {
        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = null
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        val postIt = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId)
        assertAll(
            { assertTrue(POST_IT_ID_PATTERN.matches(input = postItId)) },
            { assertEquals(rollingPaperSeq, postIt.rollingPaperSeq) },
            { assertEquals(AUTHOR_USER_SEQ, postIt.authorUserSeq) },
            { assertEquals(NICKNAME, postIt.authorName) },
            { assertEquals(CONTENT, postIt.content) },
            { assertEquals(PINK, postIt.colorCode) },
            { assertEquals(NOTE, postIt.displayStyle) },
            { assertEquals(L, postIt.textSize) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 나에게 받기에 포스트잇을 작성하면 멤버로 등록되고, 나간 뒤 다시 작성하면 다시 멤버가 된다.")
    fun personalRollingPaperMemberPostItCreateTest() {
        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = null
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )
        val joinedMemberUserSeqs = rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertAll(
            { assertEquals(listOf(AUTHOR_USER_SEQ), joinedMemberUserSeqs) },
            { assertEquals(listOf(AUTHOR_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "자신의 나에게 받기에 포스트잇을 작성하면 멤버로 등록되지 않는다.")
    fun ownerPersonalRollingPaperPostItCreateTest() {
        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = null
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertEquals(emptyList<Long>(), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).map { it.userSeq })
    }

    @Test
    @DisplayName(value = "이름을 입력해 포스트잇을 작성하면 입력한 이름이 작성자 이름으로 저장된다.")
    fun inputAuthorNamePostItCreateTest() {
        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertEquals(INPUT_AUTHOR_NAME, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).authorName)
    }

    @Test
    @DisplayName(value = "익명으로 포스트잇을 작성하면 작성자 이름은 익명으로 저장되고 작성한 사용자는 남는다.")
    fun anonymousPostItCreateTest() {
        val command = createSharedPostItCreateCommand(
            anonymous = true,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        val postIt = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId)
        assertAll(
            { assertEquals("익명", postIt.authorName) },
            { assertEquals(AUTHOR_USER_SEQ, postIt.authorUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 포스트잇을 작성하면 CommonException이 발생한다.")
    fun nonMemberPostItCreateTest() {
        val command = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 포스트잇을 작성할 수 있다.")
    fun memberPostItCreateTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )

        val command = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        assertEquals(AUTHOR_USER_SEQ, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).authorUserSeq)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 나에게 받기에 주인이 아닌 사용자가 공유 링크로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun closedRollingPaperPostItCreateTest() {
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기에 참여하지 않은 사용자가 아이디로 포스트잇을 작성하면 CommonException이 발생한다.")
    fun nonMemberPersonalPostItCreateByRollingPaperIdTest() {
        val command = createPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "다른 사용자의 나에게 받기에 참여한 멤버는 아이디로 포스트잇을 작성할 수 있다.")
    fun memberPersonalPostItCreateByRollingPaperIdTest() {
        val sharedPostItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = sharedPostItCreateCommand
        )

        val command = createPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        assertEquals(AUTHOR_USER_SEQ, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).authorUserSeq)
    }

    @Test
    @DisplayName(value = "나에게 받기에서 나간 사용자가 아이디로 포스트잇을 작성하면 CommonException이 발생한다.")
    fun leftMemberPersonalPostItCreateByRollingPaperIdTest() {
        val sharedPostItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = sharedPostItCreateCommand
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val command = createPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 나에게 받기에 참여한 멤버가 아이디로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun closedPersonalPostItCreateByRollingPaperIdTest() {
        val sharedPostItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = sharedPostItCreateCommand
        )
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val command = createPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인이 차단한 멤버가 아이디로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun blockedMemberPersonalPostItCreateByRollingPaperIdTest() {
        val sharedPostItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = sharedPostItCreateCommand
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = AUTHOR_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = createPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인을 차단한 멤버가 아이디로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun blockingMemberPersonalPostItCreateByRollingPaperIdTest() {
        val sharedPostItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = sharedPostItCreateCommand
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = OWNER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = createPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 공유 링크로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun missingShareTokenPostItCreateTest() {
        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command.copy(shareToken = "z".repeat(n = 32))
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "닉네임이 10자보다 긴 사용자가 이름 없이 포스트잇을 작성하면 닉네임의 앞 10자가 작성자 이름으로 저장된다.")
    fun longNicknamePostItCreateTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "가나다라마바사아자😀카타"
        )

        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = null
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = command
        )

        assertEquals("가나다라마바사아자😀", rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).authorName)
    }

    @Test
    @DisplayName(value = "닉네임이 공백인 사용자가 이름 없이 포스트잇을 작성하면 CommonException이 발생한다.")
    fun blankNicknamePostItCreateTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = " "
        )

        val command = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = null
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                command = command
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지해도 나에게 받기 주인은 포스트잇을 작성할 수 있다.")
    fun closedRollingPaperOwnerPostItCreateTest() {
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val command = createPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        assertEquals(OWNER_USER_SEQ, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).authorUserSeq)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼에 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItCreateTest() {
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = groupRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "작성자가 포스트잇을 수정하면 내용, 색, 모양, 글자 크기, 크기가 변경된다.")
    fun authorPostItUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        rollingPaperPostItCommandService.updateRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        val postIt = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId)
        assertAll(
            { assertEquals(UPDATED_CONTENT, postIt.content) },
            { assertEquals(BLUE, postIt.colorCode) },
            { assertEquals(TEXT, postIt.displayStyle) },
            { assertEquals(S, postIt.textSize) },
            { assertEquals(300, postIt.width) },
            { assertEquals(200, postIt.height) },
            { assertEquals(120, postIt.positionX) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기 주인이 다른 사람의 포스트잇을 수정하면 CommonException이 발생한다.")
    fun ownerPostItUpdateForbiddenTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).content) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 자신의 포스트잇을 수정할 수 있다.")
    fun memberPostItUpdateTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        rollingPaperPostItCommandService.updateRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        assertEquals(UPDATED_CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).content)
    }

    @Test
    @DisplayName(value = "함께 쓰기에서 내보낸 작성자가 포스트잇을 수정하면 CommonException이 발생한다.")
    fun removedMemberPostItUpdateTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            memberUserSeq = AUTHOR_USER_SEQ
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).content) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 포스트잇을 수정하면 RollingPaperTypeException이 발생한다.")
    fun deletedPostItUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).content) }
        )
    }

    @Test
    @DisplayName(value = "관리자가 숨긴 포스트잇을 수정하면 RollingPaperTypeException이 발생한다.")
    fun hiddenPostItUpdateTest() {
        val postIt = createHiddenPostIt()
        transactionTemplate.execute {
            rollingPaperPostItCommandRepository.save(postIt = postIt)
        }

        val command = createPostItUpdateCommand(postItId = POST_IT_ID)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = POST_IT_ID).content) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 수정하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItUpdateTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = groupRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).content) }
        )
    }

    @Test
    @DisplayName(value = "주인이 차단한 작성자가 나에게 받기의 포스트잇을 수정하면 CommonException이 발생한다.")
    fun blockedAuthorPostItUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = true,
            authorName = null
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = AUTHOR_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).content) }
        )
    }

    @Test
    @DisplayName(value = "주인과 친구를 삭제한 작성자가 나에게 받기의 포스트잇을 수정하면 CommonException이 발생한다.")
    fun deletedFriendAuthorPostItUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = true,
            authorName = null
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = AUTHOR_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = AUTHOR_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = friendDeleteCommand
        )

        val command = createPostItUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CONTENT, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).content) }
        )
    }

    @Test
    @DisplayName(value = "주인이 차단한 작성자가 나에게 받기의 포스트잇 배치를 변경하면 CommonException이 발생한다.")
    fun blockedAuthorPostItLayoutUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = true,
            authorName = null
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = AUTHOR_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = createPostItLayoutUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(120, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).positionX) }
        )
    }

    @Test
    @DisplayName(value = "작성자가 포스트잇 배치를 변경하면 위치와 회전 각도만 변경된다.")
    fun authorPostItLayoutUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItLayoutUpdateCommand(postItId = postItId)
        rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        val postIt = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId)
        assertAll(
            { assertEquals(240, postIt.positionX) },
            { assertEquals(160, postIt.positionY) },
            { assertEquals(10.toShort(), postIt.rotation) },
            { assertEquals(CONTENT, postIt.content) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기 주인은 다른 사람의 포스트잇 배치를 변경할 수 있다.")
    fun ownerPostItLayoutUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItLayoutUpdateCommand(postItId = postItId)
        rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val postIt = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId)
        assertAll(
            { assertEquals(240, postIt.positionX) },
            { assertEquals(160, postIt.positionY) },
            { assertEquals(10.toShort(), postIt.rotation) },
            { assertEquals(CONTENT, postIt.content) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 주인이 다른 사람의 포스트잇 배치를 변경하면 CommonException이 발생한다.")
    fun groupOwnerPostItLayoutUpdateForbiddenTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )

        val command = createPostItLayoutUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(120, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).positionX) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기에서 내보낸 작성자가 포스트잇 배치를 변경하면 CommonException이 발생한다.")
    fun removedMemberPostItLayoutUpdateTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            memberUserSeq = AUTHOR_USER_SEQ
        )

        val command = createPostItLayoutUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(120, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).positionX) }
        )
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇 배치를 변경하면 CommonException이 발생한다.")
    fun otherUserPostItLayoutUpdateForbiddenTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItLayoutUpdateCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(120, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).positionX) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크 재발급이 롤링 페이퍼 분산 락을 잡고 있으면 이전 공유 링크로 작성한 포스트잇은 락을 기다린 뒤 ROLLING_PAPER_NOT_FOUND 예외가 발생한다.")
    fun sharedPostItCreateWaitsForShareTokenReissueTest() {
        val lock = redissonClient.getLock("$ROLLING_PAPER_LOCK_KEY_PREFIX$rollingPaperId")
        lock.lock()
        val command = createSharedPostItCreateCommand(
            anonymous = true,
            authorName = null
        )
        val creating = CompletableFuture.supplyAsync {
            runCatching {
                rollingPaperFacade.createSharedRollingPaperPostIt(
                    tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                    command = command
                )
            }
        }
        Thread.sleep(LOCK_HOLD_MILLIS)
        val waiting = !creating.isDone
        rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )
        lock.unlock()

        val failure = creating.get(LOCK_WAIT_SECONDS, SECONDS).exceptionOrNull()
        assertAll(
            { assertTrue(waiting) },
            { assertEquals(ROLLING_PAPER_NOT_FOUND, (failure as RollingPaperTypeException).codeAndMessage) },
            { assertTrue(rollingPaperPostItQueryRepository.findVisibleByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "같은 포스트잇의 배치를 동시에 변경하면 한 요청의 위치와 회전 각도가 함께 저장된다.")
    fun concurrentPostItLayoutUpdateTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val commands = listOf(
            RollingPaperPostItLayoutUpdateCommand(
                postItId = postItId,
                positionX = 240,
                positionY = 160,
                rotation = 10
            ),
            RollingPaperPostItLayoutUpdateCommand(
                postItId = postItId,
                positionX = 100,
                positionY = 200,
                rotation = 0
            )
        )

        val results = ConcurrencyExecutor.run(
            tasks = commands.map { command ->
                {
                    rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                        tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                        command = command
                    )
                }
            }
        )

        val postIt = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId)
        val savedLayout = listOf(
            postIt.positionX,
            postIt.positionY,
            postIt.rotation.toInt()
        )
        val requestedLayouts = commands.map { listOf(it.positionX, it.positionY, it.rotation.toInt()) }
        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertTrue(requestedLayouts.contains(savedLayout)) }
        )
    }

    @Test
    @DisplayName(value = "관리자가 숨긴 포스트잇의 배치를 변경하면 RollingPaperTypeException이 발생한다.")
    fun hiddenPostItLayoutUpdateTest() {
        val postIt = createHiddenPostIt()
        transactionTemplate.execute {
            rollingPaperPostItCommandRepository.save(postIt = postIt)
        }

        val command = createPostItLayoutUpdateCommand(postItId = POST_IT_ID)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(120, rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = POST_IT_ID).positionX) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇을 신고하면 접수 상태로 신고 사유와 상세 내용이 저장된다.")
    fun postItReportTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItReportCommand(postItId = postItId)
        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val reports = findPostItReportRows(postItId = postItId)
        assertAll(
            { assertEquals(1, reports.size) },
            { assertEquals(OWNER_USER_SEQ, reports.first()["reporter_user_seq"]) },
            { assertEquals(RECEIVED.name, reports.first()["status"]) },
            { assertEquals(ABUSE.name, reports.first()["reason_code"]) },
            { assertEquals(REPORT_DETAIL, reports.first()["detail"]) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 같은 포스트잇을 다시 신고하면 RollingPaperTypeException이 발생한다.")
    fun duplicatePostItReportTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val command = createPostItReportCommand(postItId = postItId)
        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_ALREADY_REPORTED, exception.codeAndMessage) },
            { assertEquals(1, findPostItReportRows(postItId = postItId).size) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 같은 포스트잇을 동시에 신고하면 신고는 한 번만 저장된다.")
    fun concurrentPostItReportTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItReportCommand(postItId = postItId)
        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                {
                    rollingPaperPostItCommandService.reportRollingPaperPostIt(
                        tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                        command = command
                    )
                }
            }
        )

        val failures = results.mapNotNull { it.exceptionOrNull() as? RollingPaperTypeException }
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertTrue(failures.all { it.codeAndMessage == POST_IT_ALREADY_REPORTED }) },
            { assertEquals(CONCURRENT_REQUEST_COUNT - 1, failures.size) },
            { assertEquals(1, findPostItReportRows(postItId = postItId).size) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자는 이미 신고된 포스트잇을 신고할 수 있다.")
    fun otherUserPostItReportTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = createPostItReportCommand(postItId = postItId)
        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = command
        )

        assertEquals(2, findPostItReportRows(postItId = postItId).size)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 포스트잇을 신고하면 CommonException이 발생한다.")
    fun nonMemberPostItReportTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )

        val command = createPostItReportCommand(postItId = postItId)
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(0, findPostItReportRows(postItId = postItId).size) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 포스트잇을 신고하면 RollingPaperTypeException이 발생한다.")
    fun deletedPostItReportTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = createPostItReportCommand(postItId = postItId)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(0, findPostItReportRows(postItId = postItId).size) }
        )
    }

    @Test
    @DisplayName(value = "관리자가 숨긴 포스트잇을 신고하면 RollingPaperTypeException이 발생한다.")
    fun hiddenPostItReportTest() {
        val postIt = createHiddenPostIt()
        transactionTemplate.execute {
            rollingPaperPostItCommandRepository.save(postIt = postIt)
        }

        val command = createPostItReportCommand(postItId = POST_IT_ID)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(0, findPostItReportRows(postItId = POST_IT_ID).size) }
        )
    }

    @Test
    @DisplayName(value = "작성자가 포스트잇을 삭제하면 삭제 시각이 마이크로초까지 저장된다.")
    fun authorPostItDeleteTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        assertAll(
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 다른 사람의 포스트잇을 삭제할 수 있다.")
    fun ownerOtherPostItDeleteTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 익명 포스트잇을 삭제할 수 있다.")
    fun ownerAnonymousPostItDeleteTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = true,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted)
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 삭제하면 CommonException이 발생한다.")
    fun otherUserPostItDeleteForbiddenTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun missingPostItDeleteTest() {
        val command = RollingPaperPostItDeleteCommand(
            postItId = MISSING_POST_IT_ID,
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItDeleteTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = groupRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "이미 삭제한 포스트잇을 다시 삭제해도 처음 삭제 시각이 유지된다.")
    fun deletedPostItDeleteAgainTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val firstRollingPaperPostItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = firstRollingPaperPostItDeleteCommand
        )

        val secondRollingPaperPostItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT.plusSeconds(60)
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = secondRollingPaperPostItDeleteCommand
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deletedAt)
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 이미 삭제된 포스트잇을 삭제하면 CommonException이 발생한다.")
    fun otherUserDeletedPostItDeleteForbiddenTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT.plusSeconds(60)
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "복구한 포스트잇을 다시 삭제하면 새 삭제 시각이 저장된다.")
    fun restoredPostItDeleteAgainTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val firstRollingPaperPostItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = firstRollingPaperPostItDeleteCommand
        )
        val rollingPaperPostItRestoreCommand = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT.plusSeconds(5)
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = rollingPaperPostItRestoreCommand
        )

        val secondRollingPaperPostItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT.plusSeconds(60)
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = secondRollingPaperPostItDeleteCommand
        )

        assertAll(
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT.plusSeconds(60), UTC), rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "같은 포스트잇의 동시 삭제 요청이 모두 성공한다. 포스트잇이 삭제 상태로 저장된다.")
    fun concurrentPostItDeleteTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) { index ->
                {
                    val command = RollingPaperPostItDeleteCommand(
                        postItId = postItId,
                        deletedAt = DELETED_AT.plusSeconds(index.toLong())
                    )
                    rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                        tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                        command = command
                    )
                }
            }
        )

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 지 30초가 되는 시각에 복구하면 포스트잇이 복구된다.")
    fun postItRestoreWithinTimeTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT.plus(RESTORABLE_DURATION)
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        assertAll(
            { assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) },
            { assertNull(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 자신이 삭제한 다른 사람의 포스트잇을 복구할 수 있다.")
    fun ownerPostItRestoreTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인이 삭제한 포스트잇을 작성자가 복구하면 CommonException이 발생한다.")
    fun ownerDeletedPostItAuthorRestoreTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "작성자가 삭제한 포스트잇을 롤링 페이퍼 주인이 복구하면 CommonException이 발생한다.")
    fun authorDeletedPostItOwnerRestoreTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 지 30초가 지나서 복구하면 RollingPaperTypeException이 발생한다.")
    fun postItRestoreAfterTimeTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT.plus(RESTORABLE_DURATION).plusNanos(1_000)
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_RESTORE_EXPIRED, exception.codeAndMessage) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 복구하면 CommonException이 발생한다.")
    fun otherUserPostItRestoreForbiddenTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기에서 내보낸 작성자가 주인이 삭제한 포스트잇을 복구하면 CommonException이 발생한다.")
    fun removedMemberPostItRestoreTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            memberUserSeq = AUTHOR_USER_SEQ
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = postItDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT
        )
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 복구하면 RollingPaperTypeException이 발생한다.")
    fun missingPostItRestoreTest() {
        val command = RollingPaperPostItRestoreCommand(
            postItId = MISSING_POST_IT_ID,
            restoredAt = DELETED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제되지 않은 포스트잇을 복구하면 변경되지 않는다.")
    fun activePostItRestoreTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = command
        )

        assertAll(
            { assertFalse(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) },
            { assertNull(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 복구하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItRestoreTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = rollingPaperJoinCommand
        )
        val postItCreateCommand = createPostItCreateCommand(
            rollingPaperId = groupRollingPaperId,
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = postItDeleteCommand
        )
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = groupRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = DELETED_AT
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇의 수정과 삭제를 동시에 요청해도 포스트잇은 삭제 상태로 저장된다.")
    fun concurrentPostItUpdateAndDeleteTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            anonymous = false,
            authorName = INPUT_AUTHOR_NAME
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ)

        val postItUpdateCommand = createPostItUpdateCommand(postItId = postItId)
        val rollingPaperPostItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    rollingPaperPostItCommandService.updateRollingPaperPostIt(
                        tlUser = tlUser,
                        command = postItUpdateCommand
                    )
                },
                {
                    rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                        tlUser = tlUser,
                        command = rollingPaperPostItDeleteCommand
                    )
                }
            )
        )

        assertAll(
            { assertTrue(results[1].isSuccess) },
            { assertTrue(rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deleted) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = postItId).deletedAt) }
        )
    }

    private fun createRollingPaperCreateCommand(paperType: RollingPaperType): RollingPaperCreateCommand {
        return RollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = paperType,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
    }

    private fun createRollingPaperJoinCommand(): RollingPaperJoinCommand {
        return RollingPaperJoinCommand(
            shareToken = groupShareToken,
            password = null,
            joinedAt = JOINED_AT
        )
    }

    private fun createHiddenPostIt(): RollingPaperPostItJpaEntity {
        return RollingPaperPostItJpaEntity(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ,
            authorName = NICKNAME,
            _content = CONTENT,
            _colorCode = PINK,
            _displayStyle = NOTE,
            _textSize = L,
            _positionX = 120,
            _positionY = 80,
            _width = 220,
            _height = 140,
            _rotation = -5,
            hiddenAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )
    }

    private fun createPostItCreateCommand(
        rollingPaperId: String,
        anonymous: Boolean,
        authorName: String?
    ): RollingPaperPostItCreateCommand {
        return RollingPaperPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = anonymous,
            authorName = authorName,
            content = CONTENT,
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

    private fun createSharedPostItCreateCommand(
        anonymous: Boolean,
        authorName: String?
    ): RollingPaperSharedPostItCreateCommand {
        return RollingPaperSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = anonymous,
            authorName = authorName,
            content = CONTENT,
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

    private fun createPostItUpdateCommand(postItId: String): RollingPaperPostItUpdateCommand {
        return RollingPaperPostItUpdateCommand(
            postItId = postItId,
            content = UPDATED_CONTENT,
            colorCode = BLUE,
            displayStyle = TEXT,
            textSize = S,
            width = 300,
            height = 200
        )
    }

    private fun createPostItLayoutUpdateCommand(postItId: String): RollingPaperPostItLayoutUpdateCommand {
        return RollingPaperPostItLayoutUpdateCommand(
            postItId = postItId,
            positionX = 240,
            positionY = 160,
            rotation = 10
        )
    }

    private fun createPostItReportCommand(postItId: String): RollingPaperPostItReportCommand {
        return RollingPaperPostItReportCommand(
            postItId = postItId,
            reasonCode = ABUSE,
            detail = REPORT_DETAIL
        )
    }
}
