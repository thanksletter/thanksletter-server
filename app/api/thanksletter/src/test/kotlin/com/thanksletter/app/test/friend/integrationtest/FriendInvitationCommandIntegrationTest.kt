package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.app.core.friend.facade.FriendFacade
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 친구 초대 링크 발급 통합 테스트")
internal class FriendInvitationCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val INVITER_USER_SEQ = 1L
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
}
