package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportReason
import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportStatus
import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportStatus.RECEIVED
import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "rolling_paper_post_it_report")
class RollingPaperPostItReportJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "rolling_paper_post_it_seq")
    val rollingPaperPostItSeq: Long,

    @Column(name = "reporter_user_seq")
    val reporterUserSeq: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    val status: RollingPaperPostItReportStatus = RECEIVED,

    @Enumerated(EnumType.STRING)
    @Column(name = "reason_code")
    val reasonCode: RollingPaperPostItReportReason,

    @Column(name = "detail")
    val detail: String?
) : BaseEntity() {

    companion object {
        const val DETAIL_MAX_LENGTH = 500
    }
}
