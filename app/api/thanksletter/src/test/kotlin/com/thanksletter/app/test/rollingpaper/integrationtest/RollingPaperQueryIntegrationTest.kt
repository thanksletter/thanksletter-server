package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.FRIEND_ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.OPEN
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItCommandRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 조회 통합 테스트")
internal class RollingPaperQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val MEMBER_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val EARLY_MEMBER_USER_SEQ = 4L
        private const val LEFT_MEMBER_USER_SEQ = 5L
        private const val WITHDRAWN_MEMBER_USER_SEQ = 6L
        private const val GROUP_ROLLING_PAPER_ID = "grPap12345"
        private const val GROUP_SHARE_TOKEN = "grPap12345xxxxxxxxxxxxxxxxxxxxxx"
        private const val MISSING_ROLLING_PAPER_ID = "zZ9yY8xX7w"
        private const val HIDDEN_POST_IT_ID = "hD3xK9pQ2m"
        private const val OTHER_NICKNAME = "하늘"
        private const val CONTENT = "고마워"
        private const val PASSWORD = "1234"
        private const val OWNER_PROFILE_IMAGE_URL = "https://image.example.com/owner.jpg"
        private val JOINED_AT: Instant = Instant.parse("2026-11-27T11:00:00Z")
        private val DELETED_AT: Instant = Instant.parse("2026-11-27T12:00:00Z")
        private val REQUESTED_AT: Instant = Instant.parse("2026-11-28T12:00:00Z")
    }

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @Autowired
    private lateinit var rollingPaperCommandRepository: RollingPaperCommandRepository

    @Autowired
    private lateinit var rollingPaperPostItCommandRepository: RollingPaperPostItCommandRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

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
    private var rollingPaperSeq = 0L

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertUserSocialAccount(
            userSeq = MEMBER_USER_SEQ,
            nickname = "나래"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = OTHER_NICKNAME
        )
        val rollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = PERSONAL
        )
        rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        shareToken = rollingPaper.shareToken
        rollingPaperSeq = rollingPaper.seq!!
    }

    @Test
    @DisplayName(value = "주인이 롤링 페이퍼를 조회하면 삭제되거나 숨김 처리되지 않은 포스트잇만 응답한다.")
    fun ownerRollingPaperDetailTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        val visiblePostItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val deletedPostItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = deletedPostItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = postItDeleteCommand
        )
        val hiddenPostIt = createHiddenPostIt(rollingPaperSeq = rollingPaperSeq)
        transactionTemplate.execute {
            rollingPaperPostItCommandRepository.save(postIt = hiddenPostIt)
        }

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(rollingPaperId, rollingPaperDetail.rollingPaperId) },
            { assertEquals(PERSONAL, rollingPaperDetail.paperType) },
            { assertEquals(CREAM, rollingPaperDetail.backgroundColor) },
            { assertEquals(DOTS, rollingPaperDetail.backgroundPattern) },
            { assertEquals("가람", rollingPaperDetail.ownerNickname) },
            { assertEquals(listOf(visiblePostItId), rollingPaperDetail.postIts.map { it.postItId }) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇을 조회하면 작성자 식별자와 내가 작성했는지 여부를 응답한다.")
    fun postItAuthorTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(listOf(OTHER_USER_SEQ, OWNER_USER_SEQ), rollingPaperDetail.postIts.map { it.authorUserSeq }) },
            { assertEquals(listOf(false, true), rollingPaperDetail.postIts.map { it.mine }) }
        )
    }

    @Test
    @DisplayName(value = "익명 포스트잇을 조회하면 작성자 식별자를 응답하지 않는다.")
    fun anonymousPostItAuthorTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = true
        )
        val visiblePostItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(listOf(visiblePostItId), rollingPaperDetail.postIts.map { it.postItId }) },
            { assertNull(rollingPaperDetail.postIts[0].authorUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "주인이 차단한 사용자의 포스트잇은 주인의 상세와 목록 조회에서 제외한다.")
    fun blockedAuthorPostItTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val command = UserBlockCreateCommand(blockedUserSeq = OTHER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertTrue(rollingPaperDetail.postIts.isEmpty()) },
            { assertTrue(rollingPaperSummaries[0].postIts.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "주인이 차단한 사용자의 익명 포스트잇은 작성자를 알 수 없도록 상세와 목록 조회에 포함한다.")
    fun blockedAnonymousAuthorPostItTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = true
        )
        val visiblePostItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val command = UserBlockCreateCommand(blockedUserSeq = OTHER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(visiblePostItId), rollingPaperDetail.postIts.map { it.postItId }) },
            { assertEquals(listOf(visiblePostItId), rollingPaperSummaries[0].postIts.map { it.postItId }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자는 공유 링크로 나에게 받기를 조회할 수 있고 공유 링크 토큰은 응답받지 않는다.")
    fun otherUserSharedRollingPaperDetailTest() {
        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
            shareToken = shareToken,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertAll(
            { assertEquals(rollingPaperId, rollingPaperDetail.rollingPaperId) },
            { assertEquals("가람", rollingPaperDetail.ownerNickname) },
            { assertNull(rollingPaperDetail.shareToken) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 아이디로 나에게 받기를 조회하면 CommonException이 발생한다.")
    fun otherUserPersonalRollingPaperDetailByIdTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "작성한 포스트잇이 없는 나에게 받기 멤버가 아이디로 조회하면 CommonException이 발생한다.")
    fun personalMemberWithoutPostItDetailByIdTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = postItDeleteCommand
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 멤버가 멤버 목록을 조회하면 CommonException이 발생한다.")
    fun personalMemberRollingPaperMembersTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 나에게 받기를 다른 사용자가 공유 링크로 조회하면 RollingPaperTypeException이 발생한다.")
    fun closedRollingPaperOtherUserDetailTest() {
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = shareToken,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인이 차단한 사용자가 공유 링크로 나에게 받기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun blockedVisitorSharedRollingPaperDetailTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = OTHER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = shareToken,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인과 친구를 삭제한 사이면 공유 링크로 나에게 받기를 조회할 때 RollingPaperTypeException이 발생한다.")
    fun deletedFriendSharedRollingPaperDetailTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        val command = FriendDeleteCommand(
            friendUserSeq = OTHER_USER_SEQ,
            deletedAt = REQUESTED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = shareToken,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인과 친구인 사이면 공유 링크로 나에게 받기를 조회할 수 있다.")
    fun activeFriendSharedRollingPaperDetailTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )

        val detail = rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
            shareToken = shareToken,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertEquals(rollingPaperId, detail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "주인을 차단한 사용자가 공유 링크로 나에게 받기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun blockingVisitorSharedRollingPaperDetailTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = OWNER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = shareToken,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인이 아이디로 조회하면 공유 링크 토큰을 응답받는다.")
    fun ownerRollingPaperDetailShareTokenTest() {
        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(shareToken, rollingPaperDetail.shareToken) },
            { assertTrue(rollingPaperDetail.owner) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 조회하면 만든 사람이 아니어도 공유 링크 토큰을 응답받는다.")
    fun memberGroupRollingPaperDetailShareTokenTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = groupRollingPaperId,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertAll(
            { assertEquals(groupShareToken, rollingPaperDetail.shareToken) },
            { assertFalse(rollingPaperDetail.owner) }
        )
    }

    @Test
    @DisplayName(value = "멤버가 아닌 사용자가 함께 쓰기 공유 링크를 미리 보면 제목, 만든 사람, 멤버 수, 비밀번호 필요 여부를 응답한다.")
    fun nonMemberSharePreviewTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        ).copy(password = PASSWORD)
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = RollingPaperJoinCommand(
            shareToken = groupShareToken,
            password = PASSWORD,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )

        val preview = rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
            shareToken = groupShareToken,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertAll(
            { assertEquals(groupRollingPaperId, preview.rollingPaperId) },
            { assertEquals(OWNER_USER_SEQ, preview.ownerUserSeq) },
            { assertEquals("가람", preview.ownerNickname) },
            { assertEquals(2L, preview.memberCount) },
            { assertFalse(preview.member) },
            { assertTrue(preview.passwordRequired) }
        )
    }

    @Test
    @DisplayName(value = "로그인하지 않고 공유 링크 미리보기를 조회하면 제목과 주인의 닉네임, 프로필 사진 주소를 응답한다.")
    fun shareLinkPreviewTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$OWNER_USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = OWNER_PROFILE_IMAGE_URL,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val socialProfileUpdateCommand = SocialProfileUpdateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile
        )
        userCommandService.updateSocialProfile(command = socialProfileUpdateCommand)

        val preview = rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = shareToken)

        assertAll(
            { assertEquals("생일", preview.title) },
            { assertEquals("가람", preview.ownerNickname) },
            { assertEquals(OWNER_PROFILE_IMAGE_URL, preview.ownerProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 공유 링크 미리보기를 조회하면 제목과 만든 사람의 닉네임을 응답한다.")
    fun groupShareLinkPreviewTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val preview = rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = groupShareToken)

        assertAll(
            { assertEquals("생일", preview.title) },
            { assertEquals("가람", preview.ownerNickname) },
            { assertNull(preview.ownerProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "주인이 탈퇴한 공유 링크 미리보기를 조회하면 닉네임과 프로필 사진 주소는 null이다.")
    fun withdrawnOwnerShareLinkPreviewTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ))

        val preview = rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = shareToken)

        assertAll(
            { assertEquals("생일", preview.title) },
            { assertNull(preview.ownerNickname) },
            { assertNull(preview.ownerProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "공개를 중지한 공유 링크 미리보기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun closedShareLinkPreviewTest() {
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = shareToken)
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 공유 링크 미리보기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun deletedShareLinkPreviewTest() {
        val deletedRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val deletedRollingPaperId = rollingPaperCommandService.createRollingPaper(command = deletedRollingPaperCreateCommand)
        val deletedShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = deletedRollingPaperId).shareToken
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = deletedRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = deletedShareToken)
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 공유 링크를 미리 보면 멤버 여부를 응답한다.")
    fun memberSharePreviewTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = groupRollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val preview = rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
            shareToken = groupShareToken,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertAll(
            { assertTrue(preview.member) },
            { assertFalse(preview.passwordRequired) }
        )
    }

    @Test
    @DisplayName(value = "공개를 중지한 함께 쓰기 공유 링크를 멤버가 아닌 사용자가 미리 보면 RollingPaperTypeException이 발생한다.")
    fun closedLinkSharePreviewTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = groupRollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
                shareToken = groupShareToken,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 공유 링크를 미리 보면 RollingPaperTypeException이 발생한다.")
    fun personalSharePreviewTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
                shareToken = shareToken,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 멤버 목록을 조회하면 만든 사람을 먼저 두고 사용자 식별자가 아닌 참여 순서대로 응답하며 나간 멤버와 탈퇴한 사용자는 제외한다.")
    fun rollingPaperMembersTest() {
        insertUserSocialAccount(
            userSeq = EARLY_MEMBER_USER_SEQ,
            nickname = "다솜"
        )
        insertUserSocialAccount(
            userSeq = LEFT_MEMBER_USER_SEQ,
            nickname = "라온"
        )
        insertUserSocialAccount(
            userSeq = WITHDRAWN_MEMBER_USER_SEQ,
            nickname = "마루"
        )
        val groupRollingPaper = createGroupRollingPaper()
        transactionTemplate.execute {
            rollingPaperCommandRepository.save(rollingPaper = groupRollingPaper)
        }
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupRollingPaper.shareToken)
        listOf(
            EARLY_MEMBER_USER_SEQ,
            OWNER_USER_SEQ,
            LEFT_MEMBER_USER_SEQ,
            WITHDRAWN_MEMBER_USER_SEQ,
            MEMBER_USER_SEQ
        ).forEach { userSeq ->
            rollingPaperCommandService.joinRollingPaperByShareToken(
                tlUser = createThanksLetterUser(userSeq = userSeq),
                rollingPaperId = groupRollingPaper.rollingPaperId,
                command = groupJoinCommand
            )
        }
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = LEFT_MEMBER_USER_SEQ),
            rollingPaperId = groupRollingPaper.rollingPaperId
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = WITHDRAWN_MEMBER_USER_SEQ))

        val members = rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
            rollingPaperId = groupRollingPaper.rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertAll(
            { assertEquals(listOf(OWNER_USER_SEQ, EARLY_MEMBER_USER_SEQ, MEMBER_USER_SEQ), members.map { it.userSeq }) },
            { assertEquals(listOf("가람", "다솜", "나래"), members.map { it.nickname }) },
            { assertEquals(listOf(true, false, false), members.map { it.owner }) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 멤버 목록을 조회하면 CommonException이 발생한다.")
    fun nonMemberRollingPaperMembersTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = groupRollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인이 멤버 목록을 조회하면 CommonException이 발생한다.")
    fun personalRollingPaperMembersTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 친구의 나에게 받기를 조회하면 공유 링크 토큰을 응답한다.")
    fun friendRollingPaperShareTokenTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = OWNER_USER_SEQ
        )

        val friendShareToken = rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
            friendUserSeq = OWNER_USER_SEQ,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertEquals(shareToken, friendShareToken)
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자의 나에게 받기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun nonFriendRollingPaperShareTokenTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 나를 차단했으면 친구의 나에게 받기를 조회할 때 RollingPaperTypeException이 발생한다.")
    fun blockedFriendRollingPaperShareTokenTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = OWNER_USER_SEQ
        )
        val command = UserBlockCreateCommand(blockedUserSeq = OTHER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "내가 친구를 차단했으면 친구의 나에게 받기를 조회할 때 RollingPaperTypeException이 발생한다.")
    fun blockingFriendRollingPaperShareTokenTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = OWNER_USER_SEQ
        )
        val command = UserBlockCreateCommand(blockedUserSeq = OWNER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구의 나에게 받기가 없으면 RollingPaperTypeException이 발생한다.")
    fun missingFriendRollingPaperShareTokenTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = MEMBER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = MEMBER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 나에게 받기 공유 링크를 공개 중지했으면 RollingPaperTypeException이 발생한다.")
    fun closedFriendRollingPaperShareTokenTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = OWNER_USER_SEQ
        )
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지해도 주인은 롤링 페이퍼를 조회할 수 있다.")
    fun closedRollingPaperOwnerDetailTest() {
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertEquals(rollingPaperId, rollingPaperDetail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 롤링 페이퍼를 조회할 수 있다.")
    fun groupMemberRollingPaperDetailTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = groupRollingPaperId,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertEquals(GROUP, rollingPaperDetail.paperType)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 함께 쓰기도 멤버는 조회할 수 있다.")
    fun closedGroupMemberRollingPaperDetailTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = groupRollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = groupRollingPaperId,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertEquals(groupRollingPaperId, rollingPaperDetail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 조회하면 CommonException이 발생한다.")
    fun groupNonMemberRollingPaperDetailTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = groupRollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼를 주인이 조회해도 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperDetailTest() {
        val deletedRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val deletedRollingPaperId = rollingPaperCommandService.createRollingPaper(command = deletedRollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = deletedRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = deletedRollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 조회하면 RollingPaperTypeException이 발생한다.")
    fun missingRollingPaperDetailTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = MISSING_ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제 여부와 관계없이 조회하면 삭제된 롤링 페이퍼도 조회한다.")
    fun deletedRollingPaperEntityTest() {
        val deletedRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val deletedRollingPaperId = rollingPaperCommandService.createRollingPaper(command = deletedRollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = deletedRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = deletedRollingPaperId)

        assertEquals(deletedRollingPaperId, rollingPaper.rollingPaperId)
    }

    @Test
    @DisplayName(value = "첫 페이지를 조회하면 나에게 받기를 맨 앞에 두고 참여한 함께 쓰기를 최신 생성 순으로 응답한다.")
    fun rollingPaperSummariesFirstPageTest() {
        val firstGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val firstGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = firstGroupRollingPaperCreateCommand)
        val firstGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = firstGroupRollingPaperId).shareToken
        val firstGroupJoinCommand = createRollingPaperJoinCommand(shareToken = firstGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = firstGroupRollingPaperId,
            command = firstGroupJoinCommand
        )
        val secondGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val secondGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = secondGroupRollingPaperCreateCommand)
        val secondGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = secondGroupRollingPaperId).shareToken
        val secondGroupJoinCommand = createRollingPaperJoinCommand(shareToken = secondGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = secondGroupRollingPaperId,
            command = secondGroupJoinCommand
        )

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(rollingPaperId, secondGroupRollingPaperId, firstGroupRollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "조회 개수는 함께 쓰기에만 적용하고 첫 페이지에는 나에게 받기를 함께 응답한다.")
    fun rollingPaperSummariesLimitTest() {
        val firstGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val firstGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = firstGroupRollingPaperCreateCommand)
        val firstGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = firstGroupRollingPaperId).shareToken
        val firstGroupJoinCommand = createRollingPaperJoinCommand(shareToken = firstGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = firstGroupRollingPaperId,
            command = firstGroupJoinCommand
        )
        val secondGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val secondGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = secondGroupRollingPaperCreateCommand)
        val secondGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = secondGroupRollingPaperId).shareToken
        val secondGroupJoinCommand = createRollingPaperJoinCommand(shareToken = secondGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = secondGroupRollingPaperId,
            command = secondGroupJoinCommand
        )

        val cursor = Cursor(
            index = null,
            limit = 1
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(rollingPaperId, secondGroupRollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "다음 페이지를 조회하면 나에게 받기 없이 기준보다 먼저 생성된 함께 쓰기만 응답한다.")
    fun rollingPaperSummariesNextPageTest() {
        val firstGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val firstGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = firstGroupRollingPaperCreateCommand)
        val firstGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = firstGroupRollingPaperId).shareToken
        val firstGroupJoinCommand = createRollingPaperJoinCommand(shareToken = firstGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = firstGroupRollingPaperId,
            command = firstGroupJoinCommand
        )
        val secondGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val secondGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = secondGroupRollingPaperCreateCommand)
        val secondGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = secondGroupRollingPaperId).shareToken
        val secondGroupJoinCommand = createRollingPaperJoinCommand(shareToken = secondGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = secondGroupRollingPaperId,
            command = secondGroupJoinCommand
        )
        val secondGroupRollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = secondGroupRollingPaperId).seq!!

        val cursor = Cursor(
            index = secondGroupRollingPaperSeq,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(firstGroupRollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기와 나간 함께 쓰기는 응답하지 않는다.")
    fun rollingPaperSummariesExcludeTest() {
        val firstGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val firstGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = firstGroupRollingPaperCreateCommand)
        val firstGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = firstGroupRollingPaperId).shareToken
        val firstGroupJoinCommand = createRollingPaperJoinCommand(shareToken = firstGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = firstGroupRollingPaperId,
            command = firstGroupJoinCommand
        )
        val secondGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val secondGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = secondGroupRollingPaperCreateCommand)
        val secondGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = secondGroupRollingPaperId).shareToken
        val secondGroupJoinCommand = createRollingPaperJoinCommand(shareToken = secondGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = secondGroupRollingPaperId,
            command = secondGroupJoinCommand
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = firstGroupRollingPaperId
        )
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = secondGroupRollingPaperId,
            deletedAt = DELETED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = rollingPaperDeleteCommand
        )

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(rollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 커서 공유에 참여할 수 있다.")
    fun memberCursorTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )

        assertDoesNotThrow {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = groupRollingPaperId,
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
            )
        }
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 커서 공유에 참여하면 CommonException이 발생한다.")
    fun nonMemberCursorTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = groupRollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인은 커서 공유에 참여할 수 있다.")
    fun personalRollingPaperOwnerCursorTest() {
        assertDoesNotThrow {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }
    }

    @Test
    @DisplayName(value = "나에게 받기 방문자는 커서 공유에 참여할 수 있다.")
    fun personalRollingPaperVisitorCursorTest() {
        assertDoesNotThrow {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }
    }

    @Test
    @DisplayName(value = "링크가 닫힌 나에게 받기에 방문자가 커서 공유로 참여하면 RollingPaperTypeException이 발생한다.")
    fun closedPersonalRollingPaperCursorTest() {
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인이 차단한 방문자가 나에게 받기 커서 공유에 참여하면 RollingPaperTypeException이 발생한다.")
    fun blockedVisitorPersonalRollingPaperCursorTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = OTHER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "없는 롤링 페이퍼의 커서 공유에 참여하면 RollingPaperTypeException이 발생한다.")
    fun missingRollingPaperCursorTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = MISSING_ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "포스트잇을 쓴 다른 사용자의 나에게 받기를 참여한 롤링 페이퍼로 응답한다.")
    fun authoredRollingPaperSummariesTest() {
        val friendRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = PERSONAL
        )
        val friendRollingPaperId = rollingPaperCommandService.createRollingPaper(command = friendRollingPaperCreateCommand)
        val friendShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = friendRollingPaperId).shareToken
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = friendShareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = friendRollingPaperId,
            command = postItCreateCommand
        )
        val firstGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val firstGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = firstGroupRollingPaperCreateCommand)
        val firstGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = firstGroupRollingPaperId).shareToken
        val firstGroupJoinCommand = createRollingPaperJoinCommand(shareToken = firstGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = firstGroupRollingPaperId,
            command = firstGroupJoinCommand
        )

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(rollingPaperId, firstGroupRollingPaperId, friendRollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "나간 다른 사용자의 나에게 받기는 포스트잇이 남아 있어도 참여한 롤링 페이퍼에서 제외한다.")
    fun leftAuthoredRollingPaperSummariesTest() {
        val friendRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = PERSONAL
        )
        val friendRollingPaperId = rollingPaperCommandService.createRollingPaper(command = friendRollingPaperCreateCommand)
        val friendShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = friendRollingPaperId).shareToken
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = friendShareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = friendRollingPaperId,
            command = postItCreateCommand
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = friendRollingPaperId
        )

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(rollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "다른 사용자의 나에게 받기에 쓴 포스트잇을 모두 삭제하면 참여한 롤링 페이퍼에서 제외한다.")
    fun deletedAuthoredRollingPaperSummariesTest() {
        val friendRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = PERSONAL
        )
        val friendRollingPaperId = rollingPaperCommandService.createRollingPaper(command = friendRollingPaperCreateCommand)
        val friendShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = friendRollingPaperId).shareToken
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = friendShareToken,
            anonymous = false
        )
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = friendRollingPaperId,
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

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(rollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "함께 쓰기와 포스트잇을 쓴 나에게 받기를 합쳐 최신 생성 순으로 조회 개수만큼 응답하고 다음 페이지를 이어서 응답한다.")
    fun mixedRollingPaperSummariesPageTest() {
        val firstGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val firstGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = firstGroupRollingPaperCreateCommand)
        val firstGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = firstGroupRollingPaperId).shareToken
        val firstGroupJoinCommand = createRollingPaperJoinCommand(shareToken = firstGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = firstGroupRollingPaperId,
            command = firstGroupJoinCommand
        )
        val friendRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = PERSONAL
        )
        val friendRollingPaperId = rollingPaperCommandService.createRollingPaper(command = friendRollingPaperCreateCommand)
        val friendShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = friendRollingPaperId).shareToken
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = friendShareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = friendRollingPaperId,
            command = postItCreateCommand
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = friendRollingPaperId,
            command = postItCreateCommand
        )
        val secondGroupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val secondGroupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = secondGroupRollingPaperCreateCommand)
        val secondGroupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = secondGroupRollingPaperId).shareToken
        val secondGroupJoinCommand = createRollingPaperJoinCommand(shareToken = secondGroupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = secondGroupRollingPaperId,
            command = secondGroupJoinCommand
        )

        val firstCursor = Cursor(
            index = null,
            limit = 2
        )
        val firstPage = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = firstCursor
        )
        val cursor = Cursor(
            index = firstPage.last().rollingPaperSeq,
            limit = 2
        )
        val secondPage = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(rollingPaperId, secondGroupRollingPaperId, friendRollingPaperId), firstPage.map { it.rollingPaperId }) },
            { assertEquals(listOf(firstGroupRollingPaperId), secondPage.map { it.rollingPaperId }) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇을 쓰지 않은 다른 사용자의 나에게 받기와 멤버가 아닌 함께 쓰기는 포스트잇을 썼더라도 목록에 응답하지 않는다.")
    fun unrelatedRollingPaperSummariesTest() {
        val friendRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = PERSONAL
        )
        rollingPaperCommandService.createRollingPaper(command = friendRollingPaperCreateCommand)
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = groupShareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = postItCreateCommand
        )
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId
        )

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(rollingPaperId), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "포스트잇을 쓴 사용자는 아이디로 다른 사용자의 나에게 받기를 조회할 수 있고 공유 링크 토큰은 응답받지 않는다.")
    fun authorPersonalRollingPaperDetailTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertAll(
            { assertEquals(rollingPaperId, rollingPaperDetail.rollingPaperId) },
            { assertNull(rollingPaperDetail.shareToken) }
        )
    }

    @Test
    @DisplayName(value = "주인과 친구를 삭제한 사이면 포스트잇을 쓴 사용자의 상세와 목록 조회에서 나에게 받기를 제외한다.")
    fun deletedFriendAuthorRollingPaperTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        val command = FriendDeleteCommand(
            friendUserSeq = OTHER_USER_SEQ,
            deletedAt = REQUESTED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(rollingPaperSummaries.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "목록을 조회하면 롤링 페이퍼마다 주인 여부, 주인 닉네임, 삭제되거나 숨김 처리되지 않은 포스트잇을 작성 순서대로 응답한다.")
    fun rollingPaperSummariesPostItsTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = groupShareToken,
            anonymous = false
        )
        val ownerPostItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = postItCreateCommand
        )
        val otherPostItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = postItCreateCommand
        )
        val deletedPostItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = postItCreateCommand
        )
        val postItDeleteCommand = RollingPaperPostItDeleteCommand(
            postItId = deletedPostItId,
            deletedAt = DELETED_AT
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = postItDeleteCommand
        )
        val groupRollingPaperSeq = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).seq!!
        val hiddenPostIt = createHiddenPostIt(rollingPaperSeq = groupRollingPaperSeq)
        transactionTemplate.execute {
            rollingPaperPostItCommandRepository.save(postIt = hiddenPostIt)
        }

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(true, false), rollingPaperSummaries.map { it.owner }) },
            { assertEquals(listOf("가람", OTHER_NICKNAME), rollingPaperSummaries.map { it.ownerNickname }) },
            { assertEquals(listOf(emptyList(), listOf(ownerPostItId, otherPostItId)), rollingPaperSummaries.map { summary -> summary.postIts.map { it.postItId } }) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 롤링 페이퍼는 목록에서 주인 닉네임을 빈 값으로 응답한다.")
    fun withdrawnOwnerRollingPaperSummariesTest() {
        val groupRollingPaperCreateCommand = createRollingPaperCreateCommand(
            userSeq = OTHER_USER_SEQ,
            paperType = GROUP
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupShareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = groupRollingPaperId).shareToken
        val groupJoinCommand = createRollingPaperJoinCommand(shareToken = groupShareToken)
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = groupRollingPaperId,
            command = groupJoinCommand
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ))

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )

        assertEquals("", rollingPaperSummaries.last().ownerNickname)
    }

    @Test
    @DisplayName(value = "주인이 공개를 중지한 나에게 받기는 포스트잇을 쓴 사용자의 상세와 목록 조회에서 제외한다.")
    fun closedAuthoredRollingPaperTest() {
        val postItCreateCommand = createSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = false
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = postItCreateCommand
        )
        val linkStatusUpdateCommand = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = linkStatusUpdateCommand
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = rollingPaperId,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(rollingPaperSummaries.isEmpty()) }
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

    private fun createRollingPaperJoinCommand(shareToken: String): RollingPaperJoinCommand {
        return RollingPaperJoinCommand(
            shareToken = shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
    }

    private fun createSharedPostItCreateCommand(
        shareToken: String,
        anonymous: Boolean
    ): RollingPaperSharedPostItCreateCommand {
        return RollingPaperSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = anonymous,
            authorName = null,
            content = CONTENT,
            colorCode = PINK,
            displayStyle = NOTE,
            textSize = L,
            positionX = 120,
            positionY = 80,
            width = 220,
            height = 140,
            rotation = 0
        )
    }

    private fun createHiddenPostIt(rollingPaperSeq: Long): RollingPaperPostItJpaEntity {
        return RollingPaperPostItJpaEntity(
            postItId = HIDDEN_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ,
            authorName = OTHER_NICKNAME,
            _content = CONTENT,
            _colorCode = PINK,
            _displayStyle = NOTE,
            _textSize = L,
            _positionX = 120,
            _positionY = 80,
            _width = 220,
            _height = 140,
            _rotation = 0,
            hiddenAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )
    }

    private fun createGroupRollingPaper(): RollingPaperJpaEntity {
        return RollingPaperJpaEntity(
            rollingPaperId = GROUP_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP,
            _title = "생일",
            _description = null,
            _backgroundColor = CREAM,
            _backgroundPattern = DOTS,
            _shareToken = GROUP_SHARE_TOKEN,
            _linkStatus = OPEN,
            passwordHash = null
        )
    }
}
