package com.thanksletter.storage.rdb.core.notification.entity

import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime
import org.hibernate.annotations.DynamicUpdate

@Entity
@DynamicUpdate
@Table(name = "notification")
class NotificationJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type")
    val notificationType: NotificationType,

    @Column(name = "actor_user_seq")
    val actorUserSeq: Long?,

    @Column(name = "message")
    val message: String,

    @Column(name = "target_id")
    val targetId: String?,

    @Column(name = "read_at")
    private var _readAt: LocalDateTime? = null
) : BaseEntity() {

    val readAt: LocalDateTime?
        get() = _readAt

    val createdAt: LocalDateTime?
        get() = _createdAt
}
