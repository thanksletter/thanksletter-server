package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 받은 초대 조회 통합 테스트")
internal class RollingPaperInvitationQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val INVITER_USER_SEQ = 1L
        private const val INVITEE_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val DECLINED_USER_SEQ = 4L
        private const val INVITER_NICKNAME = "초대한 사람"
        private const val PAGE_LIMIT = 20
        private val JOINED_AT: Instant = Instant.parse("2026-11-27T10:00:00Z")
        private val DELETED_AT: Instant = Instant.parse("2026-11-27T11:00:00Z")
    }

    @Autowired
    private lateinit var rollingPaperInvitationQueryService: RollingPaperInvitationQueryUseCase

    @Autowired
    private lateinit var rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    private lateinit var firstRollingPaperId: String
    private lateinit var secondRollingPaperId: String

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = INVITER_USER_SEQ,
            nickname = INVITER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = INVITEE_USER_SEQ,
            nickname = "초대받은 사람"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "다른 사람"
        )
        insertUserSocialAccount(
            userSeq = DECLINED_USER_SEQ,
            nickname = "거절한 사람"
        )
        val rollingPaperCreateCommand = createRollingPaperCreateCommand()
        firstRollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        secondRollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaperJoinCommand = RollingPaperJoinCommand(
            shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = firstRollingPaperId).shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = firstRollingPaperId,
            command = rollingPaperJoinCommand
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            targetUserSeq = INVITEE_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            targetUserSeq = DECLINED_USER_SEQ
        )
    }

    @Test
    @DisplayName(value = "받은 대기 중인 초대를 최신순으로 함께 쓰기 정보, 초대한 사람, 멤버 수와 함께 조회한다.")
    fun receivedInvitationFindTest() {
        val firstInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = firstRollingPaperId,
            inviteeUserSeq = INVITEE_USER_SEQ
        )
        val firstInvitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = firstInvitationCreateCommand
        )
        val secondInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = secondRollingPaperId,
            inviteeUserSeq = INVITEE_USER_SEQ
        )
        val secondInvitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = secondInvitationCreateCommand
        )

        val invitations = findReceivedInvitations()

        assertAll(
            { assertEquals(listOf(secondInvitationSeq, firstInvitationSeq), invitations.map { it.invitationSeq }) },
            { assertEquals(firstRollingPaperId, invitations[1].rollingPaperId) },
            { assertEquals(INVITER_USER_SEQ, invitations[1].inviterUserSeq) },
            { assertEquals(INVITER_NICKNAME, invitations[1].inviterNickname) },
            { assertEquals(2L, invitations[1].memberCount) },
            { assertEquals(1L, invitations[0].memberCount) }
        )
    }

    @Test
    @DisplayName(value = "처리한 초대, 삭제된 함께 쓰기의 초대, 차단한 사람의 초대는 조회하지 않는다.")
    fun hiddenInvitationFindTest() {
        val declinedInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = firstRollingPaperId,
            inviteeUserSeq = INVITEE_USER_SEQ
        )
        val declinedInvitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = declinedInvitationCreateCommand
        )
        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            rollingPaperId = firstRollingPaperId,
            invitationSeq = declinedInvitationSeq
        )
        val secondInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = secondRollingPaperId,
            inviteeUserSeq = INVITEE_USER_SEQ
        )
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = secondInvitationCreateCommand
        )
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = secondRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )
        val rollingPaperCreateCommand = createRollingPaperCreateCommand()
        val blockedRollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val blockedInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = blockedRollingPaperId,
            inviteeUserSeq = INVITEE_USER_SEQ
        )
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = blockedInvitationCreateCommand
        )
        val command = UserBlockCreateCommand(blockedUserSeq = INVITER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            command = command
        )

        val invitations = findReceivedInvitations()

        assertEquals(0, invitations.size)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 수락을 기다리는 초대의 초대받은 사람 번호만 조회한다.")
    fun pendingInviteeFindTest() {
        val firstInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = firstRollingPaperId,
            inviteeUserSeq = INVITEE_USER_SEQ
        )
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = firstInvitationCreateCommand
        )
        val declinedInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = firstRollingPaperId,
            inviteeUserSeq = DECLINED_USER_SEQ
        )
        val declinedInvitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = declinedInvitationCreateCommand
        )
        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = DECLINED_USER_SEQ),
            rollingPaperId = firstRollingPaperId,
            invitationSeq = declinedInvitationSeq
        )
        val secondInvitationCreateCommand = RollingPaperInvitationCreateCommand(
            rollingPaperId = secondRollingPaperId,
            inviteeUserSeq = INVITEE_USER_SEQ
        )
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = secondInvitationCreateCommand
        )

        val inviteeUserSeqs = rollingPaperInvitationQueryService.findPendingRollingPaperInviteeUserSeqs(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = firstRollingPaperId
        )

        assertEquals(listOf(INVITEE_USER_SEQ), inviteeUserSeqs)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 초대 목록을 조회하면 예외가 발생한다.")
    fun pendingInviteeForbiddenTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationQueryService.findPendingRollingPaperInviteeUserSeqs(
                tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
                rollingPaperId = firstRollingPaperId
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    private fun createRollingPaperCreateCommand(): RollingPaperCreateCommand {
        return RollingPaperCreateCommand(
            userSeq = INVITER_USER_SEQ,
            paperType = GROUP,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
    }

    private fun findReceivedInvitations(): List<RollingPaperInvitationSummaryDto> {
        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        return rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            cursor = cursor
        )
    }
}
