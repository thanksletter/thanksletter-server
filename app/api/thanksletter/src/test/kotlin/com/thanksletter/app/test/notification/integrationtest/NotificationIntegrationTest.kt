package com.thanksletter.app.test.notification.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.notification.exception.NotificationCodeAndMessage.NOTIFICATION_NOT_FOUND
import com.thanksletter.app.core.notification.exception.NotificationTypeException
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.command.UserNotificationUpdateCommand
import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.domain.notification.NotificationType.FRIEND_REQUEST_RECEIVED
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.domain.notification.NotificationType.POST_IT_RECEIVED
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.M
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@DisplayName(value = "[IntegrationTest] 알림 통합 테스트")
internal class NotificationIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val SHARE_TOKEN = "rpAbc12345xxxxxxxxxxxxxxxxxxxxxx"
        private val READ_AT: Instant = Instant.parse("2026-12-20T12:00:00Z")
    }

    @Autowired
    private lateinit var notificationCommandService: NotificationCommandUseCase

    @Autowired
    private lateinit var notificationQueryService: NotificationQueryUseCase

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase

    @Autowired
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(userSeq = SENDER_USER_SEQ, nickname = "지민")
        insertUserSocialAccount(userSeq = RECIPIENT_USER_SEQ, nickname = "민서")
        insertUserSocialAccount(userSeq = OTHER_USER_SEQ, nickname = "서준")
    }

    @Test
    @DisplayName(value = "쪽지를 보내면 받은 사람에게 보낸 사람 닉네임과 쪽지 번호가 담긴 알림을 저장한다.")
    fun noteReceivedNotificationTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)

        val noteSeq = noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = NoteSendCommand(
                recipientUserSeq = RECIPIENT_USER_SEQ,
                content = "고마워",
                signature = "지민",
                fileIds = emptyList()
            )
        )

        val notification = findNotificationRows().single()
        assertAll(
            { assertEquals(RECIPIENT_USER_SEQ, notification["user_seq"]) },
            { assertEquals("NOTE_RECEIVED", notification["notification_type"]) },
            { assertEquals(SENDER_USER_SEQ, notification["actor_user_seq"]) },
            { assertEquals("지민 님이 쪽지를 보냈어요.", notification["message"]) },
            { assertEquals(noteSeq.toString(), notification["target_id"]) },
            { assertNull(notification["read_at"]) }
        )
    }

    @Test
    @DisplayName(value = "받은 사람이 보낸 사람을 차단했으면 알림을 저장하지 않는다.")
    fun blockedActorNotificationTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        insertUserBlock(blockerUserSeq = RECIPIENT_USER_SEQ, blockedUserSeq = SENDER_USER_SEQ)

        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = NoteSendCommand(
                recipientUserSeq = RECIPIENT_USER_SEQ,
                content = "고마워",
                signature = "지민",
                fileIds = emptyList()
            )
        )

        assertTrue(findNotificationRows().isEmpty())
    }

    @Test
    @DisplayName(value = "새 쪽지 알림을 끄면 쪽지는 저장하고 알림은 저장하지 않으며, 다시 켜면 알림을 저장한다.")
    fun noteNotificationSettingTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        val command = NoteSendCommand(
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        updateNotification(type = NOTE_RECEIVED, enabled = false)

        noteCommandService.sendNote(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ), command = command)
        val notificationsAfterOff = findNotificationRows()
        updateNotification(type = NOTE_RECEIVED, enabled = true)
        noteCommandService.sendNote(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ), command = command)

        assertAll(
            { assertTrue(notificationsAfterOff.isEmpty()) },
            { assertEquals(listOf("NOTE_RECEIVED"), findNotificationRows().map { it["notification_type"] }) },
            { assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM note", Int::class.java)) }
        )
    }

    @Test
    @DisplayName(value = "친구 요청 알림을 끄면 친구 요청 알림을 저장하지 않고, 다른 종류의 알림은 저장한다.")
    fun friendRequestNotificationSettingTest() {
        insertFriends(source = OTHER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        updateNotification(type = FRIEND_REQUEST_RECEIVED, enabled = false)

        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = FriendRequestCreateCommand(
                receiverUserSeq = RECIPIENT_USER_SEQ,
                requestedAt = READ_AT
            )
        )
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = NoteSendCommand(
                recipientUserSeq = RECIPIENT_USER_SEQ,
                content = "고마워",
                signature = "서준",
                fileIds = emptyList()
            )
        )

        assertEquals(listOf("NOTE_RECEIVED"), findNotificationRows().map { it["notification_type"] })
    }

    @Test
    @DisplayName(value = "롤링 페이퍼에 포스트잇을 붙이면 주인에게 알림을 저장하고, 익명이면 닉네임을 표시하지 않는다.")
    fun postItReceivedNotificationTest() {
        insertRollingPaper(rollingPaperId = ROLLING_PAPER_ID, userSeq = RECIPIENT_USER_SEQ, deleted = false)

        createPostIt(userSeq = SENDER_USER_SEQ, anonymous = false)
        createPostIt(userSeq = SENDER_USER_SEQ, anonymous = true)

        val notifications = findNotificationRows()
        assertAll(
            { assertEquals(listOf(RECIPIENT_USER_SEQ, RECIPIENT_USER_SEQ), notifications.map { it["user_seq"] }) },
            { assertEquals(listOf("POST_IT_RECEIVED", "POST_IT_RECEIVED"), notifications.map { it["notification_type"] }) },
            { assertEquals("지민 님이 '생일' 롤링 페이퍼에 포스트잇을 붙였어요.", notifications.first()["message"]) },
            { assertEquals("익명 님이 '생일' 롤링 페이퍼에 포스트잇을 붙였어요.", notifications.last()["message"]) },
            { assertEquals(ROLLING_PAPER_ID, notifications.first()["target_id"]) }
        )
    }

    @Test
    @DisplayName(value = "새 포스트잇 알림을 끄거나 주인이 직접 포스트잇을 붙이면 알림을 저장하지 않는다.")
    fun postItNotificationSettingTest() {
        insertRollingPaper(rollingPaperId = ROLLING_PAPER_ID, userSeq = RECIPIENT_USER_SEQ, deleted = false)

        createPostIt(userSeq = RECIPIENT_USER_SEQ, anonymous = false)
        updateNotification(type = POST_IT_RECEIVED, enabled = false)
        createPostIt(userSeq = SENDER_USER_SEQ, anonymous = false)

        assertTrue(findNotificationRows().isEmpty())
    }

    @Test
    @DisplayName(value = "친구 요청을 보내면 받은 사람에게, 수락하면 요청한 사람에게 알림을 저장한다.")
    fun friendNotificationTest() {
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = FriendRequestCreateCommand(
                receiverUserSeq = RECIPIENT_USER_SEQ,
                requestedAt = READ_AT
            )
        )
        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            requesterUserSeq = SENDER_USER_SEQ,
            friendRequestSeq = findFriendRequestSeq(
                requesterUserSeq = SENDER_USER_SEQ,
                receiverUserSeq = RECIPIENT_USER_SEQ
            )
        )

        val notifications = findNotificationRows()
        assertAll(
            { assertEquals(listOf(RECIPIENT_USER_SEQ, SENDER_USER_SEQ), notifications.map { it["user_seq"] }) },
            { assertEquals(listOf("FRIEND_REQUEST_RECEIVED", "FRIEND_ADDED"), notifications.map { it["notification_type"] }) },
            { assertEquals(listOf("지민 님이 친구 요청을 보냈어요.", "민서 님과 친구가 됐어요."), notifications.map { it["message"] }) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼에 초대하면 초대받은 사람에게 제목과 롤링 페이퍼 식별자가 담긴 알림을 저장한다.")
    fun rollingPaperInvitedNotificationTest() {
        val rollingPaperSeq = insertRollingPaper(rollingPaperId = ROLLING_PAPER_ID, userSeq = SENDER_USER_SEQ, deleted = false)
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(rollingPaperSeq = rollingPaperSeq, userSeq = SENDER_USER_SEQ)
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)

        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            invitationSeq = null,
            command = RollingPaperInvitationCreateCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = RECIPIENT_USER_SEQ
            )
        )

        val notification = findNotificationRows().single()
        assertAll(
            { assertEquals(RECIPIENT_USER_SEQ, notification["user_seq"]) },
            { assertEquals("ROLLING_PAPER_INVITED", notification["notification_type"]) },
            { assertEquals("지민 님이 '생일' 롤링 페이퍼에 초대했어요.", notification["message"]) },
            { assertEquals(ROLLING_PAPER_ID, notification["target_id"]) }
        )
    }

    @Test
    @DisplayName(value = "알림 목록은 최신순으로 커서 다음 알림부터 내 알림만 조회한다.")
    fun findNotificationsByCursorTest() {
        val notificationSeqs = (1..3).map { insertNotification(userSeq = RECIPIENT_USER_SEQ, message = "알림 $it") }
        insertNotification(userSeq = OTHER_USER_SEQ, message = "다른 사람 알림")
        val tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)

        val firstPage = notificationQueryService.findNotificationsByCursor(tlUser = tlUser, cursor = Cursor(index = null, limit = 2))
        val secondPage = notificationQueryService.findNotificationsByCursor(
            tlUser = tlUser,
            cursor = Cursor(index = firstPage.last().notificationSeq, limit = 2)
        )

        assertAll(
            { assertEquals(notificationSeqs.reversed().take(n = 2), firstPage.map { it.notificationSeq }) },
            { assertEquals(listOf(notificationSeqs.first()), secondPage.map { it.notificationSeq }) },
            { assertEquals(listOf("알림 3", "알림 2"), firstPage.map { it.message }) }
        )
    }

    @Test
    @DisplayName(value = "알림을 하나 읽으면 안 읽은 알림 개수가 줄고, 모두 읽으면 0개가 된다.")
    fun readNotificationTest() {
        val notificationSeqs = (1..3).map { insertNotification(userSeq = RECIPIENT_USER_SEQ, message = "알림 $it") }
        insertNotification(userSeq = OTHER_USER_SEQ, message = "다른 사람 알림")
        val tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)

        notificationCommandService.readNotification(tlUser = tlUser, notificationSeq = notificationSeqs.first(), readAt = READ_AT)
        val unreadCountAfterRead = notificationQueryService.countUnreadNotifications(tlUser = tlUser)
        notificationCommandService.readAllNotifications(tlUser = tlUser, readAt = READ_AT)

        assertAll(
            { assertEquals(2, unreadCountAfterRead) },
            { assertEquals(0, notificationQueryService.countUnreadNotifications(tlUser = tlUser)) },
            { assertEquals(1, notificationQueryService.countUnreadNotifications(tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ))) },
            { assertTrue(findNotificationRows().filter { it["user_seq"] == RECIPIENT_USER_SEQ }.all { it["read_at"] != null }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사람의 알림은 읽음 처리할 수 없다.")
    fun readOtherUserNotificationTest() {
        val notificationSeq = insertNotification(userSeq = OTHER_USER_SEQ, message = "다른 사람 알림")

        val exception = assertThrows<NotificationTypeException> {
            notificationCommandService.readNotification(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                notificationSeq = notificationSeq,
                readAt = READ_AT
            )
        }

        assertAll(
            { assertEquals(NOTIFICATION_NOT_FOUND, exception.codeAndMessage) },
            { assertNull(findNotificationRows().single()["read_at"]) }
        )
    }

    @Test
    @DisplayName(value = "이미 읽은 알림을 다시 읽어도 처음 읽은 시각을 유지한다.")
    fun readAlreadyReadNotificationTest() {
        val notificationSeq = insertNotification(userSeq = RECIPIENT_USER_SEQ, message = "알림")
        val tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)
        notificationCommandService.readNotification(tlUser = tlUser, notificationSeq = notificationSeq, readAt = READ_AT)

        notificationCommandService.readNotification(
            tlUser = tlUser,
            notificationSeq = notificationSeq,
            readAt = READ_AT.plusSeconds(60)
        )

        val readAt = findNotificationRows().single()["read_at"]
        assertNotNull(readAt)
        assertEquals("2026-12-20T12:00", readAt.toString())
    }

    private fun updateNotification(
        type: NotificationType,
        enabled: Boolean
    ) {
        userCommandService.updateNotification(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = UserNotificationUpdateCommand(
                type = type,
                enabled = enabled
            )
        )
    }

    private fun createPostIt(
        userSeq: Long,
        anonymous: Boolean
    ) {
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            rollingPaperId = ROLLING_PAPER_ID,
            command = RollingPaperSharedPostItCreateCommand(
                shareToken = SHARE_TOKEN,
                anonymous = anonymous,
                authorName = null,
                content = "고마워",
                colorCode = PINK,
                displayStyle = NOTE,
                textSize = M,
                positionX = 100,
                positionY = 100,
                width = 220,
                height = 140,
                rotation = 0
            )
        )
    }

    private fun insertNotification(
        userSeq: Long,
        message: String
    ): Long {
        jdbcTemplate.update(
            "INSERT INTO notification (user_seq, notification_type, actor_user_seq, message) VALUES (?, 'FRIEND_ADDED', ?, ?)",
            userSeq,
            SENDER_USER_SEQ,
            message
        )
        return jdbcTemplate.queryForObject("SELECT MAX(seq) FROM notification", Long::class.java)!!
    }

    private fun findNotificationRows(): List<Map<String, Any?>> {
        return jdbcTemplate.queryForList(
            "SELECT user_seq, notification_type, actor_user_seq, message, target_id, read_at FROM notification ORDER BY seq"
        )
    }
}
