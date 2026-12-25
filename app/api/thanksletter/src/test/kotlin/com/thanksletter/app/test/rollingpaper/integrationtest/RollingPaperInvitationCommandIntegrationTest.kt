package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ALREADY_ROLLING_PAPER_MEMBER
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_HANDLED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_SENT
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.ACCEPTED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.CANCELED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.DECLINED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperInvitationQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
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

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 그룹 초대 통합 테스트")
internal class RollingPaperInvitationCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val MEMBER_USER_SEQ = 2L
        private const val FRIEND_USER_SEQ = 3L
        private const val OTHER_USER_SEQ = 4L
        private const val ANOTHER_MEMBER_USER_SEQ = 5L
        private const val OWNER_NICKNAME = "주인"
        private const val FRIEND_NICKNAME = "친구"
        private const val MEMBER_NICKNAME = "멤버"
        private const val OTHER_NICKNAME = "다른 사람"
        private const val ANOTHER_MEMBER_NICKNAME = "다른 멤버"
        private const val MISSING_INVITEE_USER_SEQ = 999L
        private const val CONCURRENT_REQUEST_COUNT = 5
        private const val MEMBER_LOCK_KEY_PREFIX = "lock:rolling-paper-member:"
        private const val LOCK_HOLD_MILLIS = 500L
        private val JOINED_AT: Instant = Instant.parse("2026-12-21T12:00:00Z")
        private val DELETED_AT: Instant = Instant.parse("2026-12-21T13:00:00Z")
    }

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase

    @Autowired
    private lateinit var rollingPaperInvitationQueryService: RollingPaperInvitationQueryUseCase

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository

    @Autowired
    private lateinit var rollingPaperMemberCommandRepository: RollingPaperMemberCommandRepository

    @Autowired
    private lateinit var rollingPaperInvitationQueryRepository: RollingPaperInvitationQueryRepository

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    private lateinit var rollingPaperId: String
    private lateinit var shareToken: String
    private var rollingPaperSeq: Long = 0

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = OWNER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = MEMBER_USER_SEQ,
            nickname = MEMBER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = FRIEND_USER_SEQ,
            nickname = FRIEND_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = OTHER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = ANOTHER_MEMBER_USER_SEQ,
            nickname = ANOTHER_MEMBER_NICKNAME
        )
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        shareToken = rollingPaper.shareToken
        rollingPaperSeq = rollingPaper.seq!!
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 친구를 초대하면 대기 중인 초대가 저장된다.")
    fun memberFriendInvitationCreateTest() {
        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertEquals(MEMBER_USER_SEQ, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.inviterUserSeq) },
            { assertEquals(invitationSeq, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.seq) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 초대하면 CommonException이 발생한다.")
    fun nonMemberInvitationCreateTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNull(findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기에서 초대하면 CommonException이 발생한다.")
    fun personalRollingPaperInvitationCreateTest() {
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = MEMBER_USER_SEQ,
            paperType = PERSONAL
        )
        val personalRollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        val command = RollingPaperInvitationCreateCommand(
            rollingPaperId = personalRollingPaperId,
            inviteeUserSeq = FRIEND_USER_SEQ
        )
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자를 초대하면 CommonException이 발생한다.")
    fun nonFriendInvitationCreateTest() {
        val command = createCommand(inviteeUserSeq = OTHER_USER_SEQ)
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNull(findInvitation(inviteeUserSeq = OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "초대하는 멤버가 초대받는 친구를 차단했으면 CommonException이 발생한다.")
    fun blockedFriendInvitationCreateTest() {
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = FRIEND_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNull(findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "초대받는 친구가 초대하는 멤버를 차단했으면 대기 중인 초대가 저장된다.")
    fun blockerFriendInvitationCreateTest() {
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = MEMBER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertEquals(invitationSeq, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.seq) }
        )
    }

    @Test
    @DisplayName(value = "친구에서 삭제한 사용자를 초대하면 CommonException이 발생한다.")
    fun deletedFriendInvitationCreateTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = OTHER_USER_SEQ,
            deletedAt = JOINED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = friendDeleteCommand
        )

        val command = createCommand(inviteeUserSeq = OTHER_USER_SEQ)
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "탈퇴한 친구를 초대하면 CommonException이 발생한다.")
    fun withdrawnFriendInvitationCreateTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ))

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNull(findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "같은 친구를 동시에 초대하면 초대는 하나만 저장된다.")
    fun concurrentInvitationCreateTest() {
        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                {
                    rollingPaperInvitationCommandService.createRollingPaperInvitation(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        command = command
                    )
                }
            }
        )
        val failures = results.mapNotNull { it.exceptionOrNull() }

        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertTrue(failures.all { it is RollingPaperTypeException && it.codeAndMessage == ROLLING_PAPER_INVITATION_ALREADY_SENT }) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "이미 멤버인 친구를 초대하면 RollingPaperTypeException이 발생한다.")
    fun alreadyMemberInvitationCreateTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertEquals(ALREADY_ROLLING_PAPER_MEMBER, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "대기 중인 초대가 있는 친구를 초대하면 RollingPaperTypeException이 발생한다.")
    fun pendingInvitationCreateTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = invitationCreateCommand
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_INVITATION_ALREADY_SENT, exception.codeAndMessage) },
            { assertEquals(OWNER_USER_SEQ, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.inviterUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "거절한 친구를 다시 초대하면 같은 초대가 대기 상태로 변경되고 초대한 사용자가 변경된다.")
    fun declinedInvitationReinviteTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = invitationCreateCommand
        )
        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val reinvitedSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(invitationSeq, reinvitedSeq) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertEquals(MEMBER_USER_SEQ, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.inviterUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "나간 멤버를 다시 초대하면 수락했던 초대가 대기 상태로 변경된다.")
    fun leftMemberReinviteTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = invitationCreateCommand
        )
        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = command
        )

        assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status)
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기에서 초대하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperInvitationCreateTest() {
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "초대받은 사용자가 수락하면 초대가 수락 상태로 변경되고 멤버로 저장된다.")
    fun invitationAcceptTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(ACCEPTED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertTrue(existsActiveMember()) }
        )
    }

    @Test
    @DisplayName(value = "나갔던 멤버가 다시 받은 초대를 수락하면 기존 멤버가 다시 참여 상태로 변경된다.")
    fun leftMemberInvitationAcceptTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId
        )
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(ACCEPTED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertEquals(1, rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq).count { it.userSeq == FRIEND_USER_SEQ }) }
        )
    }

    @Test
    @DisplayName(value = "초대받은 사용자가 거절하면 초대가 거절 상태로 변경되고 멤버로 저장되지 않는다.")
    fun invitationDeclineTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(DECLINED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertFalse(existsActiveMember()) }
        )
    }

    @Test
    @DisplayName(value = "초대받지 않은 사용자가 수락하면 CommonException이 발생한다.")
    fun otherUserInvitationAcceptTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "없는 초대를 수락하면 RollingPaperTypeException이 발생한다.")
    fun notFoundInvitationAcceptTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                rollingPaperId = rollingPaperId,
                invitationSeq = Long.MAX_VALUE
            )
        }

        assertEquals(ROLLING_PAPER_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 거절한 초대를 수락하면 RollingPaperTypeException이 발생한다.")
    fun handledInvitationAcceptTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )
        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                rollingPaperId = rollingPaperId,
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_INVITATION_ALREADY_HANDLED, exception.codeAndMessage) },
            { assertFalse(existsActiveMember()) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기의 초대를 수락하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperInvitationAcceptTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                rollingPaperId = rollingPaperId,
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "초대한 멤버가 초대를 취소하면 초대가 취소 상태로 변경되고 받은 초대 목록에서 제외된다.")
    fun inviterInvitationCancelTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )
        val receivedBeforeCancel = findReceivedInvitationSeqs()

        rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = FRIEND_USER_SEQ
        )

        assertAll(
            { assertEquals(listOf(invitationSeq), receivedBeforeCancel) },
            { assertEquals(CANCELED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertTrue(findReceivedInvitationSeqs().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 생성한 사용자는 다른 멤버가 보낸 초대를 취소할 수 있다.")
    fun ownerInvitationCancelTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = FRIEND_USER_SEQ
        )

        assertEquals(CANCELED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status)
    }

    @Test
    @DisplayName(value = "초대하지 않은 멤버가 초대를 취소하면 CommonException이 발생한다.")
    fun anotherMemberInvitationCancelTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = ANOTHER_MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = ANOTHER_MEMBER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                inviteeUserSeq = FRIEND_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 초대를 취소하면 CommonException이 발생한다.")
    fun nonMemberInvitationCancelTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                inviteeUserSeq = FRIEND_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "없는 초대를 취소하면 RollingPaperTypeException이 발생한다.")
    fun notFoundInvitationCancelTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                inviteeUserSeq = MISSING_INVITEE_USER_SEQ
            )
        }

        assertEquals(ROLLING_PAPER_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 거절한 초대를 취소하면 RollingPaperTypeException이 발생한다.")
    fun handledInvitationCancelTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )
        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = rollingPaperId,
                inviteeUserSeq = FRIEND_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_INVITATION_ALREADY_HANDLED, exception.codeAndMessage) },
            { assertEquals(DECLINED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "취소한 초대의 친구를 다시 초대하면 같은 초대가 대기 상태로 변경된다.")
    fun canceledInvitationReinviteTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )
        rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = FRIEND_USER_SEQ
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val reinvitedSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(invitationSeq, reinvitedSeq) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크 참여와 초대 취소를 동시에 요청해도 취소에 성공한 초대는 수락 상태로 변경되지 않는다.")
    fun concurrentJoinAndCancelTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        val command = createRollingPaperJoinCommand()
        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    rollingPaperFacade.joinRollingPaperByShareToken(
                        tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                        command = command
                    )
                },
                {
                    rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        rollingPaperId = rollingPaperId,
                        inviteeUserSeq = FRIEND_USER_SEQ
                    )
                }
            )
        )
        val cancelResult = results[1]
        val failures = results.mapNotNull { it.exceptionOrNull() }
        val expectedStatus = if (cancelResult.isSuccess) CANCELED else ACCEPTED

        assertAll(
            { assertTrue(failures.all { it is LockTypeException || it is RollingPaperTypeException && it.codeAndMessage == ROLLING_PAPER_INVITATION_ALREADY_HANDLED }) },
            { assertTrue(results.any { it.isSuccess }) },
            { assertEquals(expectedStatus, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 내보낸 멤버를 다시 초대하고 초대를 수락하면 다시 멤버가 되고 내보낸 상태가 해제된다.")
    fun removedMemberOwnerInvitationAcceptTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = FRIEND_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(ACCEPTED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertTrue(existsActiveMember()) },
            { assertFalse(findRemovedByOwner()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만들지 않은 멤버가 내보낸 멤버를 초대하면 CommonException이 발생한다.")
    fun removedMemberInvitationCreateByMemberTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = FRIEND_USER_SEQ
        )

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNull(findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 함께 쓰기를 만들지 않은 멤버의 초대를 수락하면 CommonException이 발생하고 멤버로 변경되지 않는다.")
    fun removedMemberInvitationAcceptByMemberTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId
        )
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )
        updateLeftMemberRemovedByOwner()

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                rollingPaperId = rollingPaperId,
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertFalse(existsActiveMember()) },
            { assertTrue(findRemovedByOwner()) }
        )
    }

    @Test
    @DisplayName(value = "멤버를 내보내면 그 멤버에게 남아 있던 대기 중인 초대가 취소된다.")
    fun memberRemovePendingInvitationCancelTest() {
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )
        val rollingPaperMember = RollingPaperMemberJpaEntity(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        transactionTemplate.execute {
            rollingPaperMemberCommandRepository.save(rollingPaperMember = rollingPaperMember)
        }

        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = FRIEND_USER_SEQ
        )

        assertAll(
            { assertEquals(CANCELED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertTrue(findRemovedByOwner()) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자의 멤버 변경을 처리하는 동안 초대하면 변경이 완료될 때까지 기다린 뒤 초대가 저장된다.")
    fun invitationCreateWaitsForMemberWriteTest() {
        val lock = redissonClient.getLock("$MEMBER_LOCK_KEY_PREFIX$rollingPaperId:$FRIEND_USER_SEQ")
        val lockHeld = CountDownLatch(1)

        val command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    lock.lock()
                    lockHeld.countDown()
                    Thread.sleep(LOCK_HOLD_MILLIS)
                    val invited = findInvitation(inviteeUserSeq = FRIEND_USER_SEQ) != null
                    lock.unlock()
                    invited
                },
                {
                    lockHeld.await()
                    rollingPaperInvitationCommandService.createRollingPaperInvitation(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        command = command
                    )
                    findInvitation(inviteeUserSeq = FRIEND_USER_SEQ) != null
                }
            )
        )

        assertEquals(listOf(false, true), results.map { it.getOrThrow() })
    }

    @Test
    @DisplayName(value = "공유 링크로 참여하는 순간 새 초대가 저장되면 참여가 완료될 때 초대도 수락 상태로 변경된다.")
    fun invitationCreatedWhileJoiningAcceptTest() {
        val lock = redissonClient.getLock("$MEMBER_LOCK_KEY_PREFIX$rollingPaperId:$FRIEND_USER_SEQ")
        val lockHeld = CountDownLatch(1)

        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val command = createRollingPaperJoinCommand()
        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    lock.lock()
                    lockHeld.countDown()
                    Thread.sleep(LOCK_HOLD_MILLIS)
                    rollingPaperInvitationCommandService.createRollingPaperInvitation(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        command = invitationCreateCommand
                    )
                    lock.unlock()
                },
                {
                    lockHeld.await()
                    rollingPaperFacade.joinRollingPaperByShareToken(
                        tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                        command = command
                    )
                }
            )
        )

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertTrue(existsActiveMember()) },
            { assertEquals(ACCEPTED, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "나간 멤버가 초대를 수락하는 동안 함께 쓰기를 만든 사용자가 내보내면 CommonException이 발생하고 내보낸 상태가 유지된다.")
    fun removedWhileAcceptingInvitationTest() {
        val rollingPaperJoinCommand = createRollingPaperJoinCommand()
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaperId
        )
        val invitationCreateCommand = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            command = invitationCreateCommand
        )

        val exception = assertThrows<CommonException> {
            transactionTemplate.execute {
                rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
                    rollingPaperSeq = rollingPaperSeq,
                    userSeq = FRIEND_USER_SEQ
                )
                CompletableFuture.runAsync { updateLeftMemberRemovedByOwner() }.get()
                rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                    tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                    rollingPaperId = rollingPaperId,
                    invitationSeq = invitationSeq
                )
            }
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING, findInvitation(inviteeUserSeq = FRIEND_USER_SEQ)?.status) },
            { assertFalse(existsActiveMember()) },
            { assertTrue(findRemovedByOwner()) }
        )
    }

    private fun updateLeftMemberRemovedByOwner() {
        transactionTemplate.execute {
            rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = FRIEND_USER_SEQ
            )!!.removeByOwner()
        }
    }

    private fun findRemovedByOwner(): Boolean {
        return rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )!!.removedByOwner
    }

    private fun existsActiveMember(): Boolean {
        return rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
    }

    private fun createRollingPaperCreateCommand(
        userSeq: Long,
        paperType: RollingPaperType
    ): RollingPaperCreateCommand {
        return RollingPaperCreateCommand(
            userSeq = userSeq,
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
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
    }

    private fun createCommand(inviteeUserSeq: Long): RollingPaperInvitationCreateCommand {
        return RollingPaperInvitationCreateCommand(
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = inviteeUserSeq
        )
    }

    private fun findReceivedInvitationSeqs(): List<Long> {
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val invitations = rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            cursor = cursor
        )
        return invitations.map { it.invitationSeq }
    }

    private fun findInvitation(inviteeUserSeq: Long): RollingPaperInvitationJpaEntity? {
        return rollingPaperInvitationQueryRepository.findByRollingPaperSeqAndInviteeUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = inviteeUserSeq
        )
    }
}
