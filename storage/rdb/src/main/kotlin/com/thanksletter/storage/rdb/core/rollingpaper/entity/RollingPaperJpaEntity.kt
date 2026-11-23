package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.domain.rollingpaper.RollingPaper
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

@Entity
@Table(name = "rolling_paper")
class RollingPaperJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "id")
    val id: String,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "paper_type")
    val paperType: RollingPaperType,

    @Column(name = "title")
    val title: String,

    @Column(name = "description")
    val description: String?,

    @Enumerated(EnumType.STRING)
    @Column(name = "background_color")
    val backgroundColor: RollingPaperBackgroundColor,

    @Enumerated(EnumType.STRING)
    @Column(name = "background_pattern")
    val backgroundPattern: RollingPaperBackgroundPattern,

    @Column(name = "share_token")
    val shareToken: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "link_status")
    val linkStatus: RollingPaperLinkStatus,

    @Column(name = "deleted_at")
    val deletedAt: LocalDateTime? = null
) : BaseEntity() {

    fun toRollingPaper(): RollingPaper {
        return RollingPaper(
            seq = seq!!,
            userSeq = userSeq
        )
    }
}
