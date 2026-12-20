package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.domain.rollingpaper.RollingPaper
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.MICROS
import org.hibernate.annotations.DynamicUpdate

@Entity
@DynamicUpdate
@Table(name = "rolling_paper")
class RollingPaperJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "id")
    val rollingPaperId: String,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "paper_type")
    val paperType: RollingPaperType,

    @Column(name = "title")
    private var _title: String,

    @Column(name = "description")
    private var _description: String?,

    @Enumerated(EnumType.STRING)
    @Column(name = "background_color")
    private var _backgroundColor: RollingPaperBackgroundColor,

    @Enumerated(EnumType.STRING)
    @Column(name = "background_pattern")
    private var _backgroundPattern: RollingPaperBackgroundPattern,

    @Column(name = "share_token")
    private var _shareToken: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "link_status")
    private var _linkStatus: RollingPaperLinkStatus,

    @Column(name = "password_hash")
    val passwordHash: String?,

    @Column(name = "deleted_at")
    private var _deletedAt: LocalDateTime? = null
) : BaseEntity() {

    companion object {
        const val ID_LENGTH = 10
        const val SHARE_TOKEN_LENGTH = 32
        val RESTORABLE_DURATION: Duration = Duration.ofSeconds(30)
    }

    val deletedAt: LocalDateTime?
        get() = _deletedAt

    val title: String
        get() = _title

    val linkStatus: RollingPaperLinkStatus
        get() = _linkStatus

    val shareToken: String
        get() = _shareToken

    val description: String?
        get() = _description

    val backgroundColor: RollingPaperBackgroundColor
        get() = _backgroundColor

    val backgroundPattern: RollingPaperBackgroundPattern
        get() = _backgroundPattern

    fun isGroup(): Boolean {
        return paperType == GROUP
    }

    fun isOwnedBy(userSeq: Long): Boolean {
        return this.userSeq == userSeq
    }

    fun isLinkClosed(): Boolean {
        return linkStatus == CLOSED
    }

    fun hasPassword(): Boolean {
        return passwordHash != null
    }

    fun isClosedTo(userSeq: Long): Boolean {
        return linkStatus == CLOSED
                && !isOwnedBy(userSeq = userSeq)
    }

    fun update(
        title: String,
        description: String?,
        backgroundColor: RollingPaperBackgroundColor,
        backgroundPattern: RollingPaperBackgroundPattern
    ) {
        this._title = title
        this._description = description
        this._backgroundColor = backgroundColor
        this._backgroundPattern = backgroundPattern
    }

    fun updateShareToken(shareToken: String) {
        this._shareToken = shareToken
    }

    fun updateLinkStatus(linkStatus: RollingPaperLinkStatus) {
        this._linkStatus = linkStatus
    }

    fun isRestorableAt(restoredAt: Instant): Boolean {
        val deletedAt = _deletedAt ?: return false
        val restorableUntil = deletedAt.toInstant(UTC).plus(RESTORABLE_DURATION)
        return !restoredAt.truncatedTo(MICROS).isAfter(restorableUntil)
    }

    fun updateDeletedStatus(
        deleted: Boolean,
        deletedAt: Instant?
    ) {
        this._deleted = deleted
        this._deletedAt = deletedAt?.let { LocalDateTime.ofInstant(it.truncatedTo(MICROS), UTC) }
    }

    fun toRollingPaper(): RollingPaper {
        return RollingPaper(
            seq = seq!!,
            userSeq = userSeq,
            group = isGroup()
        )
    }
}
