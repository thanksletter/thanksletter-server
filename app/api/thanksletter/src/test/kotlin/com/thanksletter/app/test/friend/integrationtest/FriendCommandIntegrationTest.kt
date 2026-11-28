package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 친구 삭제 통합 테스트")
internal class FriendCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val FRIEND_USER_SEQ = 2L
    }

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = FRIEND_USER_SEQ,
            nickname = "민서"
        )
    }

    @Test
    @DisplayName(value = "친구를 삭제하면 친구 관계가 삭제 상태로 저장된다.")
    fun friendDeleteTest() {
        insertFriend(
            firstUserSeq = USER_SEQ,
            secondUserSeq = FRIEND_USER_SEQ,
            deleted = false
        )

        friendCommandService.deleteFriendByFriendUserSeq(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            friendUserSeq = USER_SEQ
        )

        assertTrue(findFriendRows().first()["deleted"] as Boolean)
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자를 삭제하면 FriendTypeException이 발생한다.")
    fun notFriendDeleteTest() {
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.deleteFriendByFriendUserSeq(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                friendUserSeq = FRIEND_USER_SEQ
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 삭제한 친구를 다시 삭제하면 FriendTypeException이 발생한다.")
    fun deletedFriendDeleteTest() {
        insertFriend(
            firstUserSeq = USER_SEQ,
            secondUserSeq = FRIEND_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<FriendTypeException> {
            friendCommandService.deleteFriendByFriendUserSeq(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                friendUserSeq = FRIEND_USER_SEQ
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "자기 자신을 삭제하면 CommonException이 발생한다.")
    fun selfFriendDeleteTest() {
        val exception = assertThrows<CommonException> {
            friendCommandService.deleteFriendByFriendUserSeq(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                friendUserSeq = USER_SEQ
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }
}
