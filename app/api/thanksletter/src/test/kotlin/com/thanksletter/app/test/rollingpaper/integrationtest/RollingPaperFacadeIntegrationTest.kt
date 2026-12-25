package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.PersonalRollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 생성 통합 테스트")
internal class RollingPaperFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val VISITOR_USER_SEQ = 2L
        private const val OWNER_NICKNAME = "민서"
        private const val TITLE = "생일 축하해"
        private const val PASSWORD = "1234"
        private const val PAGE_LIMIT = 10
    }

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository

    @Autowired
    private lateinit var notificationQueryService: NotificationQueryUseCase

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼를 생성하면 생성자가 멤버로 저장된다.")
    fun groupRollingPaperCreateMemberTest() {
        val command = createCommand(
            paperType = GROUP,
            password = null
        )
        val rollingPaperId = rollingPaperFacade.createRollingPaper(command = command)

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertEquals(GROUP, rollingPaper.paperType) },
            { assertNull(rollingPaper.passwordHash) },
            { assertEquals(listOf(OWNER_USER_SEQ), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 설정한 함께 쓰기 롤링 페이퍼를 생성하면 비밀번호 해시가 저장된다.")
    fun groupRollingPaperPasswordHashTest() {
        val command = createCommand(
            paperType = GROUP,
            password = PASSWORD
        )
        val rollingPaperId = rollingPaperFacade.createRollingPaper(command = command)

        val passwordHash = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).passwordHash
        assertAll(
            { assertTrue(passwordHash != PASSWORD) },
            { assertTrue(passwordEncoder.matches(PASSWORD, passwordHash)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼는 여러 장 생성할 수 있다.")
    fun multipleGroupRollingPaperCreateTest() {
        val command = createCommand(
            paperType = GROUP,
            password = null
        )
        repeat(times = 3) {
            rollingPaperFacade.createRollingPaper(command = command)
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val rollingPapers = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )
        assertEquals(3, rollingPapers.size)
    }

    @Test
    @DisplayName(value = "나에게 받기 롤링 페이퍼가 없으면 직접 생성할 수 있고 멤버는 저장하지 않는다.")
    fun personalRollingPaperCreateTest() {
        val command = createCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperFacade.createRollingPaper(command = command)

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        assertAll(
            { assertEquals(PERSONAL, rollingPaper.paperType) },
            { assertEquals(emptyList<Long>(), rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!).map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기 롤링 페이퍼가 이미 있으면 RollingPaperTypeException이 발생한다.")
    fun duplicatePersonalRollingPaperCreateRejectionTest() {
        val personalRollingPaperCreateCommand = PersonalRollingPaperCreateCommand(userSeq = OWNER_USER_SEQ)
        rollingPaperCommandService.createPersonalRollingPaperIfAbsent(command = personalRollingPaperCreateCommand)

        val command = createCommand(
            paperType = PERSONAL,
            password = null
        )
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperFacade.createRollingPaper(command = command)
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val rollingPapers = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = cursor
        )
        assertAll(
            { assertEquals(PERSONAL_ROLLING_PAPER_ALREADY_EXISTS, exception.codeAndMessage) },
            { assertEquals(1, rollingPapers.size) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크로 친구를 맺으면 친구 추가 여부와 주인 닉네임을 반환한다.")
    fun shareTokenFriendCreateTest() {
        val shareToken = createSharedRollingPaperWithUsers()

        val result = rollingPaperFacade.createFriendByShareToken(
            tlUser = createThanksLetterUser(userSeq = VISITOR_USER_SEQ),
            shareToken = shareToken
        )

        assertAll(
            { assertTrue(result.friendAdded) },
            { assertEquals(OWNER_NICKNAME, result.ownerNickname) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = VISITOR_USER_SEQ, target = OWNER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = OWNER_USER_SEQ, target = VISITOR_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "내 롤링 페이퍼의 공유 링크면 친구를 맺지 않는다.")
    fun ownShareTokenFriendTest() {
        val shareToken = createSharedRollingPaperWithUsers()

        val result = rollingPaperFacade.createFriendByShareToken(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            shareToken = shareToken
        )

        assertAll(
            { assertFalse(result.friendAdded) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = OWNER_USER_SEQ, target = OWNER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "닫힌 공유 링크로 친구를 맺으면 RollingPaperTypeException이 발생한다.")
    fun closedShareTokenFriendRejectionTest() {
        val shareToken = createSharedRollingPaperWithUsers()
        val command = RollingPaperLinkStatusUpdateCommand(
            rollingPaperId = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = shareToken).rollingPaperId,
            linkStatus = CLOSED
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperFacade.createFriendByShareToken(
                tlUser = createThanksLetterUser(userSeq = VISITOR_USER_SEQ),
                shareToken = shareToken
            )
        }

        assertAll(
            { assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = VISITOR_USER_SEQ, target = OWNER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = OWNER_USER_SEQ, target = VISITOR_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "없는 공유 링크로 친구를 맺으면 RollingPaperTypeException이 발생한다.")
    fun missingShareTokenFriendRejectionTest() {
        createSharedRollingPaperWithUsers()

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperFacade.createFriendByShareToken(
                tlUser = createThanksLetterUser(userSeq = VISITOR_USER_SEQ),
                shareToken = "missing".padEnd(
                    length = 32,
                    padChar = 'x'
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "같은 공유 링크로 동시에 친구를 맺어도 친구 관계와 알림은 하나씩만 생성된다.")
    fun concurrentShareTokenFriendCreateTest() {
        val shareToken = createSharedRollingPaperWithUsers()
        val tlUser = createThanksLetterUser(userSeq = VISITOR_USER_SEQ)

        val results = ConcurrencyExecutor.run(
            tasks = List(size = 2) {
                {
                    rollingPaperFacade.createFriendByShareToken(
                        tlUser = tlUser,
                        shareToken = shareToken
                    )
                }
            }
        )

        val friendAddedNotifications = listOf(OWNER_USER_SEQ, VISITOR_USER_SEQ)
            .flatMap {
                val cursor = Cursor(
                    index = null,
                    limit = PAGE_LIMIT
                )
                notificationQueryService.findNotificationsByCursor(
                    tlUser = createThanksLetterUser(userSeq = it),
                    cursor = cursor
                )
            }
            .filter { it.type == FRIEND_ADDED }

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(1, results.count { it.getOrNull()?.friendAdded == true }) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = VISITOR_USER_SEQ, target = OWNER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = OWNER_USER_SEQ, target = VISITOR_USER_SEQ)) },
            { assertEquals(1, friendAddedNotifications.size) }
        )
    }

    private fun createCommand(
        paperType: RollingPaperType,
        password: String?
    ): RollingPaperCreateCommand {
        return RollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = paperType,
            title = TITLE,
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = password
        )
    }

    private fun createSharedRollingPaperWithUsers(): String {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = OWNER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = VISITOR_USER_SEQ,
            nickname = "지민"
        )
        val command = createCommand(
            paperType = PERSONAL,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = command)
        return rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken
    }
}
