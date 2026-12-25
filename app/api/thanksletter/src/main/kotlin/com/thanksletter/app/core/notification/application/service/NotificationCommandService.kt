package com.thanksletter.app.core.notification.application.service

import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreatedDto
import com.thanksletter.app.core.notification.application.dto.query.NotificationDto
import com.thanksletter.app.core.notification.exception.NotificationCodeAndMessage.NOTIFICATION_NOT_FOUND
import com.thanksletter.app.core.notification.exception.NotificationTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.notification.NotificationMessage
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.notification.entity.NotificationJpaEntity
import com.thanksletter.storage.rdb.core.notification.repository.NotificationCommandRepository
import com.thanksletter.storage.rdb.core.notification.repository.NotificationQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NotificationCommandService(
    private val notificationCommandRepository: NotificationCommandRepository,
    private val notificationQueryRepository: NotificationQueryRepository,
    private val userQueryService: UserQueryUseCase,
    private val eventPublisher: ApplicationEventPublisher
) : NotificationCommandUseCase {

    @Transactional
    override fun createNotification(command: NotificationCreateCommand) {
        val disabledByRecipient = userQueryService.isNotificationDisabledByUserSeqAndType(
            userSeq = command.userSeq,
            type = command.type
        )
        if (disabledByRecipient) {
            return
        }
        val blockedByRecipient = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = command.userSeq,
            blockedUserSeq = command.actorUserSeq
        )
        if (blockedByRecipient) {
            return
        }
        val message = NotificationMessage.create(
            type = command.type,
            actorNickname = command.actorName ?: userQueryService.findNicknameByUserSeq(userSeq = command.actorUserSeq),
            targetTitle = command.targetTitle
        )
        val newNotification = NotificationJpaEntity(
            userSeq = command.userSeq,
            notificationType = command.type,
            actorUserSeq = command.actorUserSeq,
            message = message,
            targetId = command.targetId
        )
        val notification = notificationCommandRepository.save(notification = newNotification)
        val notificationCreated = NotificationCreatedDto(
            userSeq = command.userSeq,
            notification = NotificationDto.from(notification = notification)
        )
        eventPublisher.publishEvent(notificationCreated)
    }

    @Transactional
    override fun readNotification(
        tlUser: ThanksLetterUser,
        notificationSeq: Long,
        readAt: Instant
    ) {
        val exists = notificationQueryRepository.existsByNotificationSeqAndUserSeq(
            notificationSeq = notificationSeq,
            userSeq = tlUser.userSeq
        )
        if (!exists) {
            throw NotificationTypeException.from(codeAndMessage = NOTIFICATION_NOT_FOUND)
        }
        notificationCommandRepository.markReadByNotificationSeqAndUserSeq(
            notificationSeq = notificationSeq,
            userSeq = tlUser.userSeq,
            readAt = toLocalDateTime(instant = readAt)
        )
    }

    @Transactional
    override fun readAllNotifications(
        tlUser: ThanksLetterUser,
        readAt: Instant
    ) {
        notificationCommandRepository.markAllReadByUserSeq(
            userSeq = tlUser.userSeq,
            readAt = toLocalDateTime(instant = readAt)
        )
    }

    private fun toLocalDateTime(instant: Instant): LocalDateTime {
        return LocalDateTime.ofInstant(instant.truncatedTo(SECONDS), UTC)
    }
}
