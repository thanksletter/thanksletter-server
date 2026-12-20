package com.thanksletter.app.core.rollingpaper.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperInvitationJpaEntity.rollingPaperInvitationJpaEntity as rpi
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperMemberJpaEntity.rollingPaperMemberJpaEntity as rpm
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperInvitationSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperInvitationSummaryQueryRepository {

    override fun findPendingByInviteeUserSeqAndCursor(
        inviteeUserSeq: Long,
        index: Long?,
        size: Int
    ): List<RollingPaperInvitationSummaryDto> {
        val memberCount = JPAExpressions.select(rpm.count())
            .from(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rp.seq),
                rpm._deleted.isFalse
            )
        return queryFactory.select(
            Projections.constructor(
                RollingPaperInvitationSummaryDto::class.java,
                rpi.seq,
                rp.rollingPaperId,
                rp._title,
                rpi._inviterUserSeq,
                u._nickname,
                memberCount
            )
        )
            .from(rpi)
            .join(rp).on(rp.seq.eq(rpi.rollingPaperSeq))
            .join(u).on(u.seq.eq(rpi._inviterUserSeq))
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(inviteeUserSeq),
                ub.blockedUserSeq.eq(rpi._inviterUserSeq),
                ub._deleted.isFalse
            )
            .where(
                rpi.inviteeUserSeq.eq(inviteeUserSeq),
                rpi._status.eq(PENDING),
                rpi._deleted.isFalse,
                rp._deleted.isFalse,
                u._deleted.isFalse,
                ub.seq.isNull,
                index?.let { rpi.seq.lt(it) }
            )
            .orderBy(rpi.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findPendingInviteeUserSeqsByRollingPaperSeq(rollingPaperSeq: Long): List<Long> {
        return queryFactory.select(rpi.inviteeUserSeq)
            .from(rpi)
            .join(u).on(u.seq.eq(rpi.inviteeUserSeq))
            .where(
                rpi.rollingPaperSeq.eq(rollingPaperSeq),
                rpi._status.eq(PENDING),
                rpi._deleted.isFalse,
                u._deleted.isFalse
            )
            .orderBy(rpi.seq.desc())
            .fetch()
    }
}
