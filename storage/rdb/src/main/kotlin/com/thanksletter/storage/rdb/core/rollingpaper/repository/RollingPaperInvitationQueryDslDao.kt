package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperInvitationJpaEntity.rollingPaperInvitationJpaEntity as rpi
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationJpaEntity
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperInvitationQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperInvitationQueryRepository {

    override fun findByRollingPaperSeqAndInviteeUserSeq(
        rollingPaperSeq: Long,
        inviteeUserSeq: Long
    ): RollingPaperInvitationJpaEntity? {
        return queryFactory.selectFrom(rpi)
            .where(
                rpi.rollingPaperSeq.eq(rollingPaperSeq),
                rpi.inviteeUserSeq.eq(inviteeUserSeq)
            )
            .fetchOne()
    }

    override fun findActiveBySeq(seq: Long): RollingPaperInvitationJpaEntity? {
        return queryFactory.selectFrom(rpi)
            .where(
                rpi.seq.eq(seq),
                rpi._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveSeqByRollingPaperIdAndInviteeUserSeq(
        rollingPaperId: String,
        inviteeUserSeq: Long
    ): Long? {
        return queryFactory.select(rpi.seq)
            .from(rpi)
            .join(rp).on(rp.seq.eq(rpi.rollingPaperSeq))
            .where(
                rp.rollingPaperId.eq(rollingPaperId),
                rpi.inviteeUserSeq.eq(inviteeUserSeq),
                rpi._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveSeqByShareTokenAndInviteeUserSeq(
        shareToken: String,
        inviteeUserSeq: Long
    ): Long? {
        return queryFactory.select(rpi.seq)
            .from(rpi)
            .join(rp).on(rp.seq.eq(rpi.rollingPaperSeq))
            .where(
                rp._shareToken.eq(shareToken),
                rpi.inviteeUserSeq.eq(inviteeUserSeq),
                rpi._deleted.isFalse
            )
            .fetchOne()
    }
}
