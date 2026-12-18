package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendInvitationAcceptCommand
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.FRIEND
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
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
    }

    @Autowired
    private lateinit var friendInvitationCommandService: FriendInvitationCommandUseCase

    @Autowired
    private lateinit var friendFacade: FriendFacade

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
            { assertEquals(listOf(token), findFriendInvitationTokens(inviterUserSeq = INVITER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "이미 발급한 초대 링크가 있으면 같은 토큰을 응답한다.")
    fun friendInvitationReissueTest() {
        val firstToken = friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        val secondToken = friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        assertAll(
            { assertEquals(firstToken, secondToken) },
            { assertEquals(1, findFriendInvitationTokens(inviterUserSeq = INVITER_USER_SEQ).size) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 동시에 초대 링크를 발급해도 초대 링크는 하나만 저장된다.")
    fun concurrentFriendInvitationIssueTest() {
        ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                { friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ)) }
            }
        )

        assertEquals(1, findFriendInvitationTokens(inviterUserSeq = INVITER_USER_SEQ).size)
    }

    @Test
    @DisplayName(value = "초대 링크를 발급하면 초대 링크로 이동하는 ShortURL을 함께 응답한다.")
    fun friendInvitationShortUrlTest() {
        val friendInvitation = friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        val shortUrls = findShortUrlRows()
        assertAll(
            { assertTrue(SHORT_URL_PATTERN.matches(input = friendInvitation.shortUrl)) },
            { assertEquals(1, shortUrls.size) },
            { assertEquals("FRIEND_INVITATION", shortUrls.first()["target_type"]) },
            { assertEquals(friendInvitation.token, shortUrls.first()["target_token"]) }
        )
    }

    @Test
    @DisplayName(value = "초대 링크를 다시 발급하면 같은 ShortURL을 응답한다.")
    fun friendInvitationSameShortUrlTest() {
        val firstFriendInvitation = friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        val secondFriendInvitation = friendFacade.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))

        assertAll(
            { assertEquals(firstFriendInvitation.shortUrl, secondFriendInvitation.shortUrl) },
            { assertEquals(1, findShortUrlRows().size) }
        )
    }

    @Test
    @DisplayName(value = "초대 링크 자동 친구가 켜져 있으면 초대 링크를 수락할 때 바로 친구가 된다.")
    fun autoFriendInvitationAcceptTest() {
        val token = issueToken()

        val result = acceptFriendInvitation(token = token)

        assertAll(
            { assertEquals(FRIEND, result) },
            { assertEquals(2, findFriendRows().count { it["deleted"] == false }) }
        )
    }

    @Test
    @DisplayName(value = "서로 보낸 친구 요청이 대기 중일 때 초대 링크로 친구가 되면 친구 요청은 수락 상태가 된다.")
    fun pendingFriendRequestInvitationAcceptTest() {
        insertFriendRequest(
            requesterUserSeq = INVITEE_USER_SEQ,
            receiverUserSeq = INVITER_USER_SEQ,
            status = "PENDING"
        )
        val token = issueToken()

        val result = acceptFriendInvitation(token = token)

        assertAll(
            { assertEquals(FRIEND, result) },
            {
                assertEquals(
                    "ACCEPTED",
                    findFriendRequestStatus(
                        requesterUserSeq = INVITEE_USER_SEQ,
                        receiverUserSeq = INVITER_USER_SEQ
                    )
                )
            }
        )
    }

    @Test
    @DisplayName(value = "초대 링크 자동 친구가 꺼져 있으면 초대 링크를 수락할 때 초대한 사람에게 친구 요청을 보낸다.")
    fun friendRequestInvitationAcceptTest() {
        updateUserInvitationAutoFriendOff(userSeq = INVITER_USER_SEQ)
        val token = issueToken()

        val result = acceptFriendInvitation(token = token)

        assertAll(
            { assertEquals(REQUESTED, result) },
            { assertTrue(findFriendRows().isEmpty()) },
            {
                assertEquals(
                    "PENDING",
                    findFriendRequestStatus(
                        requesterUserSeq = INVITEE_USER_SEQ,
                        receiverUserSeq = INVITER_USER_SEQ
                    )
                )
            }
        )
    }

    @Test
    @DisplayName(value = "내 초대 링크를 수락하면 CommonException이 발생한다.")
    fun ownFriendInvitationAcceptRejectionTest() {
        val token = issueToken()

        val exception = assertThrows<CommonException> {
            friendFacade.acceptFriendInvitation(
                tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
                command = FriendInvitationAcceptCommand(
                    token = token,
                    requestedAt = Instant.now()
                )
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 친구인 사람의 초대 링크를 수락하면 FriendTypeException이 발생한다.")
    fun alreadyFriendInvitationAcceptRejectionTest() {
        insertFriends(
            source = INVITER_USER_SEQ,
            target = INVITEE_USER_SEQ,
            deleted = false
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
        insertUserBlock(
            blockerUserSeq = INVITEE_USER_SEQ,
            blockedUserSeq = INVITER_USER_SEQ
        )
        val token = issueToken()

        val exception = assertThrows<CommonException> {
            acceptFriendInvitation(token = token)
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(findFriendRows().isEmpty()) }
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

        assertEquals(2, findFriendRows().size)
    }

    private fun issueToken(): String {
        return friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))
    }

    private fun acceptFriendInvitation(token: String): FriendRequestResult {
        return friendFacade.acceptFriendInvitation(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            command = FriendInvitationAcceptCommand(
                token = token,
                requestedAt = Instant.now()
            )
        )
    }
}
