package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.DECLINED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import java.time.LocalDateTime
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
        private const val FIRST_ROLLING_PAPER_ID = "rpFir12345"
        private const val SECOND_ROLLING_PAPER_ID = "rpSec12345"
        private const val INVITER_NICKNAME = "초대한 사람"
        private const val PAGE_LIMIT = 20
        private val DELETED_AT: LocalDateTime = LocalDateTime.of(2026, 11, 27, 11, 0)
    }

    @Autowired
    private lateinit var rollingPaperInvitationQueryService: RollingPaperInvitationQueryUseCase

    private var firstRollingPaperSeq: Long = 0
    private var secondRollingPaperSeq: Long = 0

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
        firstRollingPaperSeq = insertGroupRollingPaper(rollingPaperId = FIRST_ROLLING_PAPER_ID)
        secondRollingPaperSeq = insertGroupRollingPaper(rollingPaperId = SECOND_ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = firstRollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
    }

    @Test
    @DisplayName(value = "받은 대기 중인 초대를 최신순으로 함께 쓰기 정보, 초대한 사람, 멤버 수와 함께 조회한다.")
    fun receivedInvitationFindTest() {
        val firstInvitationSeq = insertInvitation(
            rollingPaperSeq = firstRollingPaperSeq,
            status = PENDING.name
        )
        val secondInvitationSeq = insertInvitation(
            rollingPaperSeq = secondRollingPaperSeq,
            status = PENDING.name
        )

        val invitations = findReceivedInvitations()

        assertAll(
            { assertEquals(listOf(secondInvitationSeq, firstInvitationSeq), invitations.map { it.invitationSeq }) },
            { assertEquals(FIRST_ROLLING_PAPER_ID, invitations[1].rollingPaperId) },
            { assertEquals(INVITER_USER_SEQ, invitations[1].inviterUserSeq) },
            { assertEquals(INVITER_NICKNAME, invitations[1].inviterNickname) },
            { assertEquals(2L, invitations[1].memberCount) },
            { assertEquals(1L, invitations[0].memberCount) }
        )
    }

    @Test
    @DisplayName(value = "처리한 초대, 삭제된 함께 쓰기의 초대, 차단한 사람의 초대는 조회하지 않는다.")
    fun hiddenInvitationFindTest() {
        insertInvitation(
            rollingPaperSeq = firstRollingPaperSeq,
            status = DECLINED.name
        )
        insertInvitation(
            rollingPaperSeq = secondRollingPaperSeq,
            status = PENDING.name
        )
        updateRollingPaperDeletion(
            rollingPaperId = SECOND_ROLLING_PAPER_ID,
            deletedAt = DELETED_AT
        )
        val blockedRollingPaperSeq = insertGroupRollingPaper(rollingPaperId = "rpBlo12345")
        insertInvitation(
            rollingPaperSeq = blockedRollingPaperSeq,
            status = PENDING.name
        )
        insertUserBlock(
            blockerUserSeq = INVITEE_USER_SEQ,
            blockedUserSeq = INVITER_USER_SEQ
        )

        val invitations = findReceivedInvitations()

        assertEquals(0, invitations.size)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 수락을 기다리는 초대의 초대받은 사람 번호를 최신순으로 조회한다.")
    fun pendingInviteeFindTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "다른 사람"
        )
        insertInvitation(
            rollingPaperSeq = firstRollingPaperSeq,
            status = PENDING.name
        )
        insertRollingPaperInvitation(
            rollingPaperSeq = firstRollingPaperSeq,
            inviterUserSeq = INVITER_USER_SEQ,
            inviteeUserSeq = DECLINED_USER_SEQ,
            status = DECLINED.name
        )
        insertInvitation(
            rollingPaperSeq = secondRollingPaperSeq,
            status = PENDING.name
        )

        val inviteeUserSeqs = rollingPaperInvitationQueryService.findPendingRollingPaperInviteeUserSeqs(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = FIRST_ROLLING_PAPER_ID
        )

        assertEquals(listOf(INVITEE_USER_SEQ), inviteeUserSeqs)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 초대 목록을 조회하면 예외가 발생한다.")
    fun pendingInviteeForbiddenTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperInvitationQueryService.findPendingRollingPaperInviteeUserSeqs(
                tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
                rollingPaperId = FIRST_ROLLING_PAPER_ID
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    private fun insertGroupRollingPaper(rollingPaperId: String): Long {
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = rollingPaperId,
            userSeq = INVITER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = rollingPaperId)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = INVITER_USER_SEQ
        )
        return rollingPaperSeq
    }

    private fun insertInvitation(
        rollingPaperSeq: Long,
        status: String
    ): Long {
        return insertRollingPaperInvitation(
            rollingPaperSeq = rollingPaperSeq,
            inviterUserSeq = INVITER_USER_SEQ,
            inviteeUserSeq = INVITEE_USER_SEQ,
            status = status
        )
    }

    private fun findReceivedInvitations(): List<RollingPaperInvitationSummaryDto> {
        return rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )
    }
}
