package com.thanksletter.app.test.notification.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestCreateCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.app.core.notification.exception.NotificationCodeAndMessage.NOTIFICATION_NOT_FOUND
import com.thanksletter.app.core.notification.exception.NotificationTypeException
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserNotificationUpdateCommand
import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.domain.notification.NotificationType.FRIEND_REQUEST_RECEIVED
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.domain.notification.NotificationType.POST_IT_RECEIVED
import com.thanksletter.domain.notification.NotificationType.ROLLING_PAPER_INVITED
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.notification.repository.NotificationQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.M
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 알림 통합 테스트")
internal class NotificationIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val PAGE_SIZE = 20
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

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var friendRequestQueryService: FriendRequestQueryUseCase

    @Autowired
    private lateinit var notificationQueryRepository: NotificationQueryRepository

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(userSeq = SENDER_USER_SEQ, nickname = "지민")
        insertUserSocialAccount(userSeq = RECIPIENT_USER_SEQ, nickname = "민서")
        insertUserSocialAccount(userSeq = OTHER_USER_SEQ, nickname = "서준")
    }

    @Test
    @DisplayName(value = "쪽지를 보내면 받은 사람에게 보낸 사람 닉네임과 쪽지 번호가 담긴 알림을 저장한다.")
    fun noteReceivedNotificationTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )

        val command = NoteSendCommand(
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        val noteSeq = noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val senderNotifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = SENDER_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        val notification = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        ).single { it.notificationType != FRIEND_ADDED }
        assertAll(
            { assertTrue(senderNotifications.all { it.notificationType == FRIEND_ADDED }) },
            { assertEquals(NOTE_RECEIVED, notification.notificationType) },
            { assertEquals(SENDER_USER_SEQ, notification.actorUserSeq) },
            { assertEquals("지민 님이 쪽지를 보냈어요.", notification.message) },
            { assertEquals(noteSeq.toString(), notification.targetId) },
            { assertNull(notification.readAt) }
        )
    }

    @Test
    @DisplayName(value = "받은 사람이 보낸 사람을 차단했으면 알림을 저장하지 않는다.")
    fun blockedActorNotificationTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = userBlockCreateCommand
        )
        val previousNotifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )

        val command = NoteSendCommand(
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val notifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        assertEquals(previousNotifications.map { it.seq }, notifications.map { it.seq })
    }

    @Test
    @DisplayName(value = "새 쪽지 알림을 끄면 쪽지는 저장하고 알림은 저장하지 않으며, 다시 켜면 알림을 저장한다.")
    fun noteNotificationSettingTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val command = NoteSendCommand(
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        updateNotification(type = NOTE_RECEIVED, enabled = false)

        noteCommandService.sendNote(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ), command = command)
        val notificationsAfterOff = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        updateNotification(type = NOTE_RECEIVED, enabled = true)
        noteCommandService.sendNote(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ), command = command)

        val notificationsAfterOn = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        val cursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )
        assertAll(
            { assertEquals(listOf(FRIEND_ADDED), notificationsAfterOff.map { it.notificationType }) },
            { assertEquals(listOf(NOTE_RECEIVED, FRIEND_ADDED), notificationsAfterOn.map { it.notificationType }) },
            { assertEquals(2, notes.size) }
        )
    }

    @Test
    @DisplayName(value = "친구 요청 알림을 끄면 친구 요청 알림을 저장하지 않고, 다른 종류의 알림은 저장한다.")
    fun friendRequestNotificationSettingTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        updateNotification(type = FRIEND_REQUEST_RECEIVED, enabled = false)

        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECIPIENT_USER_SEQ,
            requestedAt = READ_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = friendRequestCreateCommand
        )
        val noteSendCommand = NoteSendCommand(
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            signature = "서준",
            fileIds = emptyList()
        )
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = noteSendCommand
        )

        val notifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        assertEquals(listOf(NOTE_RECEIVED, FRIEND_ADDED), notifications.map { it.notificationType })
    }

    @Test
    @DisplayName(value = "롤링 페이퍼에 포스트잇을 붙이면 주인에게 알림을 저장하고, 익명이면 닉네임을 표시하지 않는다.")
    fun postItReceivedNotificationTest() {
        val rollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = RECIPIENT_USER_SEQ,
            paperType = PERSONAL,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        createPostIt(
            rollingPaperId = rollingPaperId,
            userSeq = SENDER_USER_SEQ,
            anonymous = false
        )
        createPostIt(
            rollingPaperId = rollingPaperId,
            userSeq = SENDER_USER_SEQ,
            anonymous = true
        )

        val senderNotifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = SENDER_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        val notifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        assertAll(
            { assertTrue(senderNotifications.isEmpty()) },
            { assertEquals(listOf(POST_IT_RECEIVED, POST_IT_RECEIVED), notifications.map { it.notificationType }) },
            { assertEquals("지민 님이 '생일' 롤링 페이퍼에 포스트잇을 붙였어요.", notifications.last().message) },
            { assertEquals("익명 님이 '생일' 롤링 페이퍼에 포스트잇을 붙였어요.", notifications.first().message) },
            { assertEquals(rollingPaperId, notifications.last().targetId) }
        )
    }

    @Test
    @DisplayName(value = "새 포스트잇 알림을 끄거나 주인이 직접 포스트잇을 붙이면 알림을 저장하지 않는다.")
    fun postItNotificationSettingTest() {
        val rollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = RECIPIENT_USER_SEQ,
            paperType = PERSONAL,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)

        createPostIt(
            rollingPaperId = rollingPaperId,
            userSeq = RECIPIENT_USER_SEQ,
            anonymous = false
        )
        updateNotification(type = POST_IT_RECEIVED, enabled = false)
        createPostIt(
            rollingPaperId = rollingPaperId,
            userSeq = SENDER_USER_SEQ,
            anonymous = false
        )

        val senderNotifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = SENDER_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        val notifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        assertAll(
            { assertTrue(senderNotifications.isEmpty()) },
            { assertTrue(notifications.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "친구 요청을 보내면 받은 사람에게, 수락하면 요청한 사람에게 알림을 저장한다.")
    fun friendNotificationTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECIPIENT_USER_SEQ,
            requestedAt = READ_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            requesterUserSeq = SENDER_USER_SEQ,
            friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
                requesterUserSeq = SENDER_USER_SEQ,
                receiverUserSeq = RECIPIENT_USER_SEQ
            )!!.seq!!
        )

        val recipientNotification = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        ).single()
        val senderNotification = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = SENDER_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        ).single()
        assertAll(
            { assertEquals(FRIEND_REQUEST_RECEIVED, recipientNotification.notificationType) },
            { assertEquals("지민 님이 친구 요청을 보냈어요.", recipientNotification.message) },
            { assertEquals(FRIEND_ADDED, senderNotification.notificationType) },
            { assertEquals("민서 님과 친구가 됐어요.", senderNotification.message) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼에 초대하면 초대받은 사람에게 제목과 롤링 페이퍼 식별자가 담긴 알림을 저장한다.")
    fun rollingPaperInvitedNotificationTest() {
        val rollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = SENDER_USER_SEQ,
            paperType = GROUP,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )

        val command = RollingPaperInvitationCreateCommand(
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = RECIPIENT_USER_SEQ
        )
        rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val senderNotifications = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = SENDER_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        )
        val notification = notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = RECIPIENT_USER_SEQ,
            index = null,
            size = PAGE_SIZE
        ).single { it.notificationType != FRIEND_ADDED }
        assertAll(
            { assertTrue(senderNotifications.all { it.notificationType == FRIEND_ADDED }) },
            { assertEquals(ROLLING_PAPER_INVITED, notification.notificationType) },
            { assertEquals("지민 님이 '생일' 롤링 페이퍼에 초대했어요.", notification.message) },
            { assertEquals(rollingPaperId, notification.targetId) }
        )
    }

    @Test
    @DisplayName(value = "알림 목록은 최신순으로 커서 다음 알림부터 내 알림만 조회한다.")
    fun findNotificationsByCursorTest() {
        (1..3).forEach {
            val notificationCreateCommand = NotificationCreateCommand(
                userSeq = RECIPIENT_USER_SEQ,
                type = FRIEND_ADDED,
                actorUserSeq = SENDER_USER_SEQ,
                actorName = "친구 $it"
            )
            notificationCommandService.createNotification(command = notificationCreateCommand)
        }
        val otherNotificationCreateCommand = NotificationCreateCommand(
            userSeq = OTHER_USER_SEQ,
            type = FRIEND_ADDED,
            actorUserSeq = SENDER_USER_SEQ,
            actorName = "다른 친구"
        )
        notificationCommandService.createNotification(command = otherNotificationCreateCommand)
        val tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)

        val firstPage = notificationQueryService.findNotificationsByCursor(tlUser = tlUser, cursor = Cursor(index = null, limit = 2))
        val secondPage = notificationQueryService.findNotificationsByCursor(
            tlUser = tlUser,
            cursor = Cursor(index = firstPage.last().notificationSeq, limit = 2)
        )

        assertAll(
            { assertEquals(listOf("친구 3 님과 친구가 됐어요.", "친구 2 님과 친구가 됐어요."), firstPage.map { it.message }) },
            { assertEquals(listOf("친구 1 님과 친구가 됐어요."), secondPage.map { it.message }) }
        )
    }

    @Test
    @DisplayName(value = "알림을 하나 읽으면 안 읽은 알림 개수가 줄고, 모두 읽으면 0개가 된다.")
    fun readNotificationTest() {
        (1..3).forEach {
            val notificationCreateCommand = NotificationCreateCommand(
                userSeq = RECIPIENT_USER_SEQ,
                type = FRIEND_ADDED,
                actorUserSeq = SENDER_USER_SEQ,
                actorName = "친구 $it"
            )
            notificationCommandService.createNotification(command = notificationCreateCommand)
        }
        val otherNotificationCreateCommand = NotificationCreateCommand(
            userSeq = OTHER_USER_SEQ,
            type = FRIEND_ADDED,
            actorUserSeq = SENDER_USER_SEQ,
            actorName = "다른 친구"
        )
        notificationCommandService.createNotification(command = otherNotificationCreateCommand)
        val tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)
        val notificationsCursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        val notifications = notificationQueryService.findNotificationsByCursor(
            tlUser = tlUser,
            cursor = notificationsCursor
        )

        notificationCommandService.readNotification(
            tlUser = tlUser,
            notificationSeq = notifications.last().notificationSeq,
            readAt = READ_AT
        )
        val unreadCountAfterRead = notificationQueryService.countUnreadNotifications(tlUser = tlUser)
        notificationCommandService.readAllNotifications(tlUser = tlUser, readAt = READ_AT)

        val cursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        val readNotifications = notificationQueryService.findNotificationsByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        assertAll(
            { assertEquals(2, unreadCountAfterRead) },
            { assertEquals(0, notificationQueryService.countUnreadNotifications(tlUser = tlUser)) },
            { assertEquals(1, notificationQueryService.countUnreadNotifications(tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ))) },
            { assertEquals(3, readNotifications.count { it.readAt != null }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사람의 알림은 읽음 처리할 수 없다.")
    fun readOtherUserNotificationTest() {
        val command = NotificationCreateCommand(
            userSeq = OTHER_USER_SEQ,
            type = FRIEND_ADDED,
            actorUserSeq = SENDER_USER_SEQ,
            actorName = "다른 친구"
        )
        notificationCommandService.createNotification(command = command)
        val otherUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        val notificationSeqCursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        val notificationSeq = notificationQueryService.findNotificationsByCursor(
            tlUser = otherUser,
            cursor = notificationSeqCursor
        ).single().notificationSeq

        val exception = assertThrows<NotificationTypeException> {
            notificationCommandService.readNotification(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                notificationSeq = notificationSeq,
                readAt = READ_AT
            )
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        val notifications = notificationQueryService.findNotificationsByCursor(
            tlUser = otherUser,
            cursor = cursor
        )
        assertAll(
            { assertEquals(NOTIFICATION_NOT_FOUND, exception.codeAndMessage) },
            { assertNull(notifications.single().readAt) }
        )
    }

    @Test
    @DisplayName(value = "이미 읽은 알림을 다시 읽어도 처음 읽은 시각을 유지한다.")
    fun readAlreadyReadNotificationTest() {
        val command = NotificationCreateCommand(
            userSeq = RECIPIENT_USER_SEQ,
            type = FRIEND_ADDED,
            actorUserSeq = SENDER_USER_SEQ,
            actorName = "친구"
        )
        notificationCommandService.createNotification(command = command)
        val tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)
        val notificationSeqCursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        val notificationSeq = notificationQueryService.findNotificationsByCursor(
            tlUser = tlUser,
            cursor = notificationSeqCursor
        ).single().notificationSeq
        notificationCommandService.readNotification(tlUser = tlUser, notificationSeq = notificationSeq, readAt = READ_AT)

        notificationCommandService.readNotification(
            tlUser = tlUser,
            notificationSeq = notificationSeq,
            readAt = READ_AT.plusSeconds(60)
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        val notifications = notificationQueryService.findNotificationsByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        assertEquals("2026-12-20T12:00", notifications.single().readAt.toString())
    }

    private fun updateNotification(
        type: NotificationType,
        enabled: Boolean
    ) {
        val command = UserNotificationUpdateCommand(
            type = type,
            enabled = enabled
        )
        userCommandService.updateNotification(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
    }

    private fun createPostIt(
        rollingPaperId: String,
        userSeq: Long,
        anonymous: Boolean
    ) {
        val command = RollingPaperSharedPostItCreateCommand(
            shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken,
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
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            rollingPaperId = rollingPaperId,
            command = command
        )
    }
}
