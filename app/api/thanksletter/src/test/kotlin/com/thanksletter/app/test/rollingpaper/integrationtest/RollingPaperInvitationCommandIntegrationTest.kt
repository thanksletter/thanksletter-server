package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ALREADY_ROLLING_PAPER_MEMBER
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_HANDLED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_SENT
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.ACCEPTED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.CANCELED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.DECLINED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val SHARE_TOKEN = "rpAbc12345xxxxxxxxxxxxxxxxxxxxxx"
        private const val FRIEND_NICKNAME = "친구"
        private const val MEMBER_NICKNAME = "멤버"
        private const val MISSING_INVITEE_USER_SEQ = 999L
        private const val CONCURRENT_REQUEST_COUNT = 5
        private const val MEMBER_WRITE_LOCK_KEY_PREFIX = "lock:rolling-paper-member-write:"
        private const val LOCK_HOLD_MILLIS = 500L
        private val JOINED_AT: Instant = Instant.parse("2026-12-21T12:00:00Z")
        private val DELETED_AT: LocalDateTime = LocalDateTime.of(2026, 11, 27, 11, 0)
    }

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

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

    private var rollingPaperSeq: Long = 0

    @BeforeEach
    fun setUp() {
        rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )
        insertFriends(
            source = MEMBER_USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )
        insertUserSocialAccount(
            userSeq = FRIEND_USER_SEQ,
            nickname = FRIEND_NICKNAME
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 친구를 초대하면 대기 중인 초대가 저장된다.")
    fun memberFriendInvitationCreateTest() {
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            invitationSeq = null,
            command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        )

        assertAll(
            { assertEquals(PENDING.name, findStatus()) },
            { assertEquals(MEMBER_USER_SEQ, findInviterUserSeq()) },
            { assertEquals(invitationSeq, findSeq()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 초대하면 CommonException이 발생한다.")
    fun nonMemberInvitationCreateTest() {
        insertFriends(
            source = OTHER_USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(0, countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기에서 초대하면 CommonException이 발생한다.")
    fun personalRollingPaperInvitationCreateTest() {
        val personalRollingPaperId = "rpPer12345"
        insertRollingPaper(
            rollingPaperId = personalRollingPaperId,
            userSeq = MEMBER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = RollingPaperInvitationCreateCommand(
                    rollingPaperId = personalRollingPaperId,
                    inviteeUserSeq = FRIEND_USER_SEQ
                )
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자를 초대하면 CommonException이 발생한다.")
    fun nonFriendInvitationCreateTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = OTHER_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(0, countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "초대하는 멤버가 초대받는 친구를 차단했으면 CommonException이 발생한다.")
    fun blockedFriendInvitationCreateTest() {
        insertUserBlock(
            blockerUserSeq = MEMBER_USER_SEQ,
            blockedUserSeq = FRIEND_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(0, countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "초대받는 친구가 초대하는 멤버를 차단했으면 대기 중인 초대가 저장된다.")
    fun blockerFriendInvitationCreateTest() {
        insertUserBlock(
            blockerUserSeq = FRIEND_USER_SEQ,
            blockedUserSeq = MEMBER_USER_SEQ
        )

        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            invitationSeq = null,
            command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        )

        assertAll(
            { assertEquals(PENDING.name, findStatus()) },
            { assertEquals(invitationSeq, findSeq()) }
        )
    }

    @Test
    @DisplayName(value = "친구에서 삭제한 사용자를 초대하면 CommonException이 발생한다.")
    fun deletedFriendInvitationCreateTest() {
        insertFriends(
            source = MEMBER_USER_SEQ,
            target = OTHER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "탈퇴한 친구를 초대하면 CommonException이 발생한다.")
    fun withdrawnFriendInvitationCreateTest() {
        updateUserDeleted(userSeq = FRIEND_USER_SEQ)

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(null, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "같은 친구를 동시에 초대하면 초대는 하나만 저장된다.")
    fun concurrentInvitationCreateTest() {
        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                {
                    rollingPaperInvitationCommandService.createRollingPaperInvitation(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        invitationSeq = null,
                        command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
                    )
                }
            }
        )
        val failures = results.mapNotNull { it.exceptionOrNull() }

        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertTrue(failures.all { it is RollingPaperTypeException && it.codeAndMessage == ROLLING_PAPER_INVITATION_ALREADY_SENT }) },
            { assertEquals(PENDING.name, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "이미 멤버인 친구를 초대하면 RollingPaperTypeException이 발생한다.")
    fun alreadyMemberInvitationCreateTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
            )
        }

        assertEquals(ALREADY_ROLLING_PAPER_MEMBER, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "대기 중인 초대가 있는 친구를 초대하면 RollingPaperTypeException이 발생한다.")
    fun pendingInvitationCreateTest() {
        insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = OWNER_USER_SEQ,
            inviteeUserSeq = FRIEND_USER_SEQ,
            status = PENDING.name
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_INVITATION_ALREADY_SENT, exception.codeAndMessage) },
            { assertEquals(OWNER_USER_SEQ, findInviterUserSeq()) }
        )
    }

    @Test
    @DisplayName(value = "거절한 친구를 다시 초대하면 같은 초대가 대기 상태로 변경되고 초대한 사용자가 변경된다.")
    fun declinedInvitationReinviteTest() {
        val invitationSeq = insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = OWNER_USER_SEQ,
            inviteeUserSeq = FRIEND_USER_SEQ,
            status = DECLINED.name
        )

        val reinvitedSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            invitationSeq = null,
            command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        )

        assertAll(
            { assertEquals(invitationSeq, reinvitedSeq) },
            { assertEquals(PENDING.name, findStatus()) },
            { assertEquals(MEMBER_USER_SEQ, findInviterUserSeq()) },
            { assertEquals(1, countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "나간 멤버를 다시 초대하면 수락했던 초대가 대기 상태로 변경된다.")
    fun leftMemberReinviteTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = OWNER_USER_SEQ,
            inviteeUserSeq = FRIEND_USER_SEQ,
            status = ACCEPTED.name
        )

        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            invitationSeq = null,
            command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        )

        assertEquals(PENDING.name, findStatus())
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기에서 초대하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperInvitationCreateTest() {
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = DELETED_AT
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "초대받은 사용자가 수락하면 초대가 수락 상태로 변경되고 멤버로 저장된다.")
    fun invitationAcceptTest() {
        val invitationSeq = insertPendingInvitation()

        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(ACCEPTED.name, findStatus()) },
            { assertTrue(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(FRIEND_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "나갔던 멤버가 다시 받은 초대를 수락하면 기존 멤버가 다시 참여 상태로 변경된다.")
    fun leftMemberInvitationAcceptTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        val invitationSeq = insertPendingInvitation()

        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(ACCEPTED.name, findStatus()) },
            { assertEquals(1, findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).count { it == FRIEND_USER_SEQ }) }
        )
    }

    @Test
    @DisplayName(value = "초대받은 사용자가 거절하면 초대가 거절 상태로 변경되고 멤버로 저장되지 않는다.")
    fun invitationDeclineTest() {
        val invitationSeq = insertPendingInvitation()

        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(DECLINED.name, findStatus()) },
            { assertFalse(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(FRIEND_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "초대받지 않은 사용자가 수락하면 CommonException이 발생한다.")
    fun otherUserInvitationAcceptTest() {
        val invitationSeq = insertPendingInvitation()

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING.name, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "없는 초대를 수락하면 RollingPaperTypeException이 발생한다.")
    fun notFoundInvitationAcceptTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                invitationSeq = Long.MAX_VALUE
            )
        }

        assertEquals(ROLLING_PAPER_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 거절한 초대를 수락하면 RollingPaperTypeException이 발생한다.")
    fun handledInvitationAcceptTest() {
        val invitationSeq = insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = MEMBER_USER_SEQ,
            inviteeUserSeq = FRIEND_USER_SEQ,
            status = DECLINED.name
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_INVITATION_ALREADY_HANDLED, exception.codeAndMessage) },
            { assertFalse(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(FRIEND_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기의 초대를 수락하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperInvitationAcceptTest() {
        val invitationSeq = insertPendingInvitation()
        updateRollingPaperDeletion(
            rollingPaperId = ROLLING_PAPER_ID,
            deletedAt = DELETED_AT
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(PENDING.name, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "초대한 멤버가 초대를 취소하면 초대가 취소 상태로 변경되고 받은 초대 목록에서 제외된다.")
    fun inviterInvitationCancelTest() {
        insertUserSocialAccount(
            userSeq = MEMBER_USER_SEQ,
            nickname = MEMBER_NICKNAME
        )
        val invitationSeq = insertPendingInvitation()
        val receivedBeforeCancel = findReceivedInvitationSeqs()

        rollingPaperFacade.cancelRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            inviteeUserSeq = FRIEND_USER_SEQ
        )

        assertAll(
            { assertEquals(listOf(invitationSeq), receivedBeforeCancel) },
            { assertEquals(CANCELED.name, findStatus()) },
            { assertTrue(findReceivedInvitationSeqs().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 생성한 사용자는 다른 멤버가 보낸 초대를 취소할 수 있다.")
    fun ownerInvitationCancelTest() {
        insertPendingInvitation()

        rollingPaperFacade.cancelRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            inviteeUserSeq = FRIEND_USER_SEQ
        )

        assertEquals(CANCELED.name, findStatus())
    }

    @Test
    @DisplayName(value = "초대하지 않은 멤버가 초대를 취소하면 CommonException이 발생한다.")
    fun anotherMemberInvitationCancelTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = ANOTHER_MEMBER_USER_SEQ
        )
        insertPendingInvitation()

        val exception = assertThrows<CommonException> {
            rollingPaperFacade.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = ANOTHER_MEMBER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = FRIEND_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING.name, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 초대를 취소하면 CommonException이 발생한다.")
    fun nonMemberInvitationCancelTest() {
        insertPendingInvitation()

        val exception = assertThrows<CommonException> {
            rollingPaperFacade.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = FRIEND_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING.name, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "없는 초대를 취소하면 RollingPaperTypeException이 발생한다.")
    fun notFoundInvitationCancelTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperFacade.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = MISSING_INVITEE_USER_SEQ
            )
        }

        assertEquals(ROLLING_PAPER_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 거절한 초대를 취소하면 RollingPaperTypeException이 발생한다.")
    fun handledInvitationCancelTest() {
        insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = MEMBER_USER_SEQ,
            inviteeUserSeq = FRIEND_USER_SEQ,
            status = DECLINED.name
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperFacade.cancelRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = FRIEND_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_INVITATION_ALREADY_HANDLED, exception.codeAndMessage) },
            { assertEquals(DECLINED.name, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "취소한 초대의 친구를 다시 초대하면 같은 초대가 대기 상태로 변경된다.")
    fun canceledInvitationReinviteTest() {
        val invitationSeq = insertPendingInvitation()
        rollingPaperFacade.cancelRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            inviteeUserSeq = FRIEND_USER_SEQ
        )

        val reinvitedSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            invitationSeq = null,
            command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        )

        assertAll(
            { assertEquals(invitationSeq, reinvitedSeq) },
            { assertEquals(PENDING.name, findStatus()) },
            { assertEquals(1, countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크 참여와 초대 취소를 동시에 요청해도 취소에 성공한 초대는 수락 상태로 변경되지 않는다.")
    fun concurrentJoinAndCancelTest() {
        insertPendingInvitation()

        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    rollingPaperFacade.joinRollingPaperByShareToken(
                        tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                        command = RollingPaperJoinCommand(
                            shareToken = SHARE_TOKEN,
                            password = null,
                            joinedAt = JOINED_AT
                        )
                    )
                },
                {
                    rollingPaperFacade.cancelRollingPaperInvitation(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        rollingPaperId = ROLLING_PAPER_ID,
                        inviteeUserSeq = FRIEND_USER_SEQ
                    )
                }
            )
        )
        val cancelResult = results[1]
        val failures = results.mapNotNull { it.exceptionOrNull() }
        val expectedStatus = if (cancelResult.isSuccess) CANCELED.name else ACCEPTED.name

        assertAll(
            { assertTrue(failures.all { it is LockTypeException || it is RollingPaperTypeException && it.codeAndMessage == ROLLING_PAPER_INVITATION_ALREADY_HANDLED }) },
            { assertTrue(results.any { it.isSuccess }) },
            { assertEquals(expectedStatus, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만든 사용자가 내보낸 멤버를 다시 초대하고 초대를 수락하면 다시 멤버가 되고 내보낸 상태가 해제된다.")
    fun removedMemberOwnerInvitationAcceptTest() {
        insertRemovedMember()
        insertFriends(
            source = OWNER_USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            invitationSeq = null,
            command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
        )

        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            invitationSeq = invitationSeq
        )

        assertAll(
            { assertEquals(ACCEPTED.name, findStatus()) },
            { assertTrue(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(FRIEND_USER_SEQ)) },
            { assertFalse(findRemovedByOwner()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기를 만들지 않은 멤버가 내보낸 멤버를 초대하면 CommonException이 발생한다.")
    fun removedMemberInvitationCreateByMemberTest() {
        insertRemovedMember()

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                invitationSeq = null,
                command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(0, countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 함께 쓰기를 만들지 않은 멤버의 초대를 수락하면 CommonException이 발생하고 멤버로 변경되지 않는다.")
    fun removedMemberInvitationAcceptByMemberTest() {
        insertRemovedMember()
        val invitationSeq = insertPendingInvitation()

        val exception = assertThrows<CommonException> {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                invitationSeq = invitationSeq
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING.name, findStatus()) },
            { assertFalse(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(FRIEND_USER_SEQ)) },
            { assertTrue(findRemovedByOwner()) }
        )
    }

    @Test
    @DisplayName(value = "멤버를 내보내면 그 멤버에게 남아 있던 대기 중인 초대가 취소된다.")
    fun memberRemovePendingInvitationCancelTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        insertPendingInvitation()

        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            memberUserSeq = FRIEND_USER_SEQ
        )

        assertAll(
            { assertEquals(CANCELED.name, findStatus()) },
            { assertTrue(findRemovedByOwner()) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자의 멤버 변경을 처리하는 동안 초대하면 변경이 완료될 때까지 기다린 뒤 초대가 저장된다.")
    fun invitationCreateWaitsForMemberWriteTest() {
        val lock = redissonClient.getLock("$MEMBER_WRITE_LOCK_KEY_PREFIX$ROLLING_PAPER_ID:$FRIEND_USER_SEQ")
        val lockHeld = CountDownLatch(1)

        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    lock.lock()
                    lockHeld.countDown()
                    Thread.sleep(LOCK_HOLD_MILLIS)
                    val invitationCount = countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)
                    lock.unlock()
                    invitationCount
                },
                {
                    lockHeld.await()
                    rollingPaperInvitationCommandService.createRollingPaperInvitation(
                        tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
                        invitationSeq = null,
                        command = createCommand(inviteeUserSeq = FRIEND_USER_SEQ)
                    )
                    countRollingPaperInvitations(rollingPaperSeq = rollingPaperSeq)
                }
            )
        )

        assertEquals(listOf(0, 1), results.map { it.getOrThrow() })
    }

    @Test
    @DisplayName(value = "공유 링크로 참여하는 순간 새 초대가 저장되면 참여가 완료될 때 초대도 수락 상태로 변경된다.")
    fun invitationCreatedWhileJoiningAcceptTest() {
        val lock = redissonClient.getLock("$MEMBER_WRITE_LOCK_KEY_PREFIX$ROLLING_PAPER_ID:$FRIEND_USER_SEQ")
        val lockHeld = CountDownLatch(1)

        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    lock.lock()
                    lockHeld.countDown()
                    Thread.sleep(LOCK_HOLD_MILLIS)
                    insertPendingInvitation()
                    lock.unlock()
                },
                {
                    lockHeld.await()
                    rollingPaperFacade.joinRollingPaperByShareToken(
                        tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                        command = RollingPaperJoinCommand(
                            shareToken = SHARE_TOKEN,
                            password = null,
                            joinedAt = JOINED_AT
                        )
                    )
                }
            )
        )

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertTrue(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(FRIEND_USER_SEQ)) },
            { assertEquals(ACCEPTED.name, findStatus()) }
        )
    }

    @Test
    @DisplayName(value = "나간 멤버가 초대를 수락하는 동안 함께 쓰기를 만든 사용자가 내보내면 CommonException이 발생하고 내보낸 상태가 유지된다.")
    fun removedWhileAcceptingInvitationTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        jdbcTemplate.update(
            "UPDATE rolling_paper_member SET deleted = TRUE WHERE rolling_paper_seq = ? AND user_seq = ?",
            rollingPaperSeq,
            FRIEND_USER_SEQ
        )
        val invitationSeq = insertPendingInvitation()

        val exception = assertThrows<CommonException> {
            transactionTemplate.execute {
                rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
                    rollingPaperSeq = rollingPaperSeq,
                    userSeq = FRIEND_USER_SEQ
                )
                CompletableFuture.runAsync { insertRemovedMemberState() }.get()
                rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                    tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                    invitationSeq = invitationSeq
                )
            }
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING.name, findStatus()) },
            { assertFalse(findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq).contains(FRIEND_USER_SEQ)) },
            { assertTrue(findRemovedByOwner()) }
        )
    }

    private fun insertRemovedMemberState() {
        updateRollingPaperMemberRemovedByOwner(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
    }

    private fun insertRemovedMember() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
        updateRollingPaperMemberRemovedByOwner(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
    }

    private fun findRemovedByOwner(): Boolean {
        return findRollingPaperMemberRemovedByOwner(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = FRIEND_USER_SEQ
        )
    }

    private fun insertPendingInvitation(): Long {
        return insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = MEMBER_USER_SEQ,
            inviteeUserSeq = FRIEND_USER_SEQ,
            status = PENDING.name
        )
    }

    private fun createCommand(inviteeUserSeq: Long): RollingPaperInvitationCreateCommand {
        return RollingPaperInvitationCreateCommand(
            rollingPaperId = ROLLING_PAPER_ID,
            inviteeUserSeq = inviteeUserSeq
        )
    }

    private fun findReceivedInvitationSeqs(): List<Long> {
        val invitations = rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )
        return invitations.map { it.invitationSeq }
    }

    private fun findStatus(): String? {
        return findRollingPaperInvitationStatus(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = FRIEND_USER_SEQ
        )
    }

    private fun findInviterUserSeq(): Long? {
        return findRollingPaperInvitationInviterUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = FRIEND_USER_SEQ
        )
    }

    private fun findSeq(): Long {
        return findRollingPaperInvitationSeq(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = FRIEND_USER_SEQ
        )
    }
}
