package com.thanksletter.app.core.notification.application.service

import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.notification.application.dto.query.NotificationDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.notification.repository.NotificationQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NotificationQueryService(
    private val notificationQueryRepository: NotificationQueryRepository
) : NotificationQueryUseCase {

    @Transactional(readOnly = true)
    override fun findNotificationsByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NotificationDto> {
        return notificationQueryRepository.findByUserSeqAndCursor(
            userSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        ).map { NotificationDto.from(notification = it) }
    }

    @Transactional(readOnly = true)
    override fun countUnreadNotifications(tlUser: ThanksLetterUser): Long {
        return notificationQueryRepository.countUnreadByUserSeq(userSeq = tlUser.userSeq)
    }
}
