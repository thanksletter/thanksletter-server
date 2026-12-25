package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendInvitationAcceptCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult.FRIEND
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.shorturl.application.ShortUrlQueryUseCase
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.domain.friend.FriendRequestStatus.ACCEPTED
import com.thanksletter.domain.friend.FriendRequestStatus.PENDING
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 친구 초대 링크 발급과 수락 통합 테스트")
internal class FriendInvitationCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val INVITER_USER_SEQ = 1L
        private const val INVITEE_USER_SEQ = 2L
        private const val CONCURRENT_REQUEST_COUNT = 3
        private val TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{32}$")
        private val SHORT_URL_PATTERN = Regex(pattern = "^https://tl\\.example/s/[A-Za-z0-9]{8}$")
        private val REQUESTED_AT: Instant = Instant.parse("2026-11-28T12:00:00Z")
    }

    @Autowired
    private lateinit var friendInvitationCommandService: FriendInvitationCommandUseCase

    @Autowired
    private lateinit var friendFacade: FriendFacade

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendRequestQueryService: FriendRequestQueryUseCase

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var friendInvitationQueryService: FriendInvitationQueryUseCase

    @Autowired
    private lateinit var shortUrlQueryService: ShortUrlQueryUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = INVITER_USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = INVITEE_USER_SEQ,
            nickname = "민준"
        )
    }

    @Test
    @DisplayName(value = "초대 링크를 처음 발급하면 영문과 숫자 32자 토큰이 저장된다.")
    fun friendInvitationIssueTest() {
        val token = friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        assertAll(
            { assertTrue(TOKEN_PATTERN.matches(input = token)) },
            { assertEquals(INVITER_USER_SEQ, friendInvitationQueryService.findInviterUserSeqByToken(tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ), token = token)) }
        )
    }

    @Test
    @DisplayName(value = "이미 발급한 초대 링크가 있으면 같은 토큰을 응답한다.")
    fun friendInvitationReissueTest() {
        val firstToken = friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        val secondToken = friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        assertEquals(firstToken, secondToken)
    }

    @Test
    @DisplayName(value = "같은 사용자가 동시에 초대 링크를 발급해도 초대 링크는 하나만 저장된다.")
    fun concurrentFriendInvitationIssueTest() {
        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                { friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ)) }
            }
        )

        val savedToken = friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))
        assertAll(
            { assertEquals(setOf(savedToken), results.mapNotNull { it.getOrNull()?.token }.toSet()) },
            { assertEquals(INVITER_USER_SEQ, friendInvitationQueryService.findInviterUserSeqByToken(tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ), token = savedToken)) }
        )
    }

    @Test
    @DisplayName(value = "초대 링크를 발급하면 초대 링크로 이동하는 ShortURL을 함께 응답한다.")
    fun friendInvitationShortUrlTest() {
        val friendInvitation = friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        val redirectUrl = shortUrlQueryService.findRedirectUrlByCode(code = friendInvitation.shortUrl.substringAfterLast(delimiter = "/"))
        assertAll(
            { assertTrue(SHORT_URL_PATTERN.matches(input = friendInvitation.shortUrl)) },
            { assertTrue(redirectUrl.endsWith(suffix = friendInvitation.token)) }
        )
    }

    @Test
    @DisplayName(value = "초대 링크를 다시 발급하면 같은 ShortURL을 응답한다.")
    fun friendInvitationSameShortUrlTest() {
        val firstFriendInvitation = friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        val secondFriendInvitation = friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        assertEquals(firstFriendInvitation.shortUrl, secondFriendInvitation.shortUrl)
    }

    @Test
    @DisplayName(value = "초대 링크 자동 친구가 켜져 있으면 초대 링크를 수락할 때 바로 친구가 된다.")
    fun autoFriendInvitationAcceptTest() {
        val token = issueToken()

        val result = acceptFriendInvitation(token = token)

        assertAll(
            { assertEquals(FRIEND, result) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITER_USER_SEQ, target = INVITEE_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITEE_USER_SEQ, target = INVITER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "서로 보낸 친구 요청이 대기 중일 때 초대 링크로 친구가 되면 친구 요청은 수락 상태가 된다.")
    fun pendingFriendRequestInvitationAcceptTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = INVITER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            command = command
        )
        val token = issueToken()

        val result = acceptFriendInvitation(token = token)

        assertAll(
            { assertEquals(FRIEND, result) },
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = INVITEE_USER_SEQ, receiverUserSeq = INVITER_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "초대 링크 자동 친구가 꺼져 있으면 초대 링크를 수락할 때 초대한 사람에게 친구 요청을 보낸다.")
    fun friendRequestInvitationAcceptTest() {
        val command = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = false)
        userCommandService.updateInvitationAutoFriend(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            command = command
        )
        val token = issueToken()

        val result = acceptFriendInvitation(token = token)

        assertAll(
            { assertEquals(REQUESTED, result) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITER_USER_SEQ, target = INVITEE_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITEE_USER_SEQ, target = INVITER_USER_SEQ)) },
            { assertEquals(PENDING, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = INVITEE_USER_SEQ, receiverUserSeq = INVITER_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "내 초대 링크를 수락하면 CommonException이 발생한다.")
    fun ownFriendInvitationAcceptRejectionTest() {
        val token = issueToken()

        val command = FriendInvitationAcceptCommand(
            token = token,
            requestedAt = Instant.now()
        )
        val exception = assertThrows<CommonException> {
            friendFacade.acceptFriendInvitation(
                tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
                command = command
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 친구인 사람의 초대 링크를 수락하면 FriendTypeException이 발생한다.")
    fun alreadyFriendInvitationAcceptRejectionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            targetUserSeq = INVITEE_USER_SEQ
        )
        val token = issueToken()

        val exception = assertThrows<FriendTypeException> {
            acceptFriendInvitation(token = token)
        }

        assertEquals(ALREADY_FRIEND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "차단한 사람의 초대 링크를 수락하면 CommonException이 발생한다.")
    fun blockedInviterInvitationAcceptRejectionTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = INVITER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            command = command
        )
        val token = issueToken()

        val exception = assertThrows<CommonException> {
            acceptFriendInvitation(token = token)
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITER_USER_SEQ, target = INVITEE_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITEE_USER_SEQ, target = INVITER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "없는 초대 링크를 수락하면 FriendTypeException이 발생한다.")
    fun unknownFriendInvitationAcceptRejectionTest() {
        val exception = assertThrows<FriendTypeException> {
            acceptFriendInvitation(token = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF")
        }

        assertEquals(FRIEND_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "같은 초대 링크를 동시에 수락해도 친구 관계는 한 번만 저장된다.")
    fun concurrentFriendInvitationAcceptTest() {
        val token = issueToken()

        ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                { acceptFriendInvitation(token = token) }
            }
        )

        assertAll(
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITER_USER_SEQ, target = INVITEE_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = INVITEE_USER_SEQ, target = INVITER_USER_SEQ)) }
        )
    }

    private fun issueToken(): String {
        return friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))
    }

    private fun acceptFriendInvitation(token: String): FriendRequestResult {
        val command = FriendInvitationAcceptCommand(
            token = token,
            requestedAt = Instant.now()
        )
        return friendFacade.acceptFriendInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            command = command
        )
    }
}
