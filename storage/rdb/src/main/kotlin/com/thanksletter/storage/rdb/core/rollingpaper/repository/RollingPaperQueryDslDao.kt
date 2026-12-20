package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperHiddenJpaEntity.rollingPaperHiddenJpaEntity as rph
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperMemberJpaEntity.rollingPaperMemberJpaEntity as rpm
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItJpaEntity.rollingPaperPostItJpaEntity as rpp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import jakarta.persistence.LockModeType.PESSIMISTIC_READ
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : RollingPaperQueryRepository {

    override fun findActiveByRollingPaperSeq(rollingPaperSeq: Long): RollingPaperJpaEntity? {
        return queryFactory.selectFrom(rp)
            .where(
                rp.seq.eq(rollingPaperSeq),
                rp._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity? {
        return queryFactory.selectFrom(rp)
            .where(
                rp.rollingPaperId.eq(rollingPaperId),
                rp._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveByShareToken(shareToken: String): RollingPaperJpaEntity? {
        return queryFactory.selectFrom(rp)
            .where(
                rp._shareToken.eq(shareToken),
                rp._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveByShareTokenForShare(shareToken: String): RollingPaperJpaEntity? {
        return queryFactory.selectFrom(rp)
            .where(
                rp._shareToken.eq(shareToken),
                rp._deleted.isFalse
            )
            .setLockMode(PESSIMISTIC_READ)
            .fetchOne()
    }

    override fun findByRollingPaperIdForUpdate(rollingPaperId: String): RollingPaperJpaEntity? {
        return queryFactory.selectFrom(rp)
            .where(rp.rollingPaperId.eq(rollingPaperId))
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
    }

    override fun findActivePersonalByUserSeq(userSeq: Long): RollingPaperJpaEntity? {
        return queryFactory.selectFrom(rp)
            .where(
                rp.userSeq.eq(userSeq),
                rp.paperType.eq(PERSONAL),
                rp._deleted.isFalse
            )
            .orderBy(rp.seq.desc())
            .fetchFirst()
    }

    override fun findActiveParticipatedByUserSeqAndCursor(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<RollingPaperJpaEntity> {
        val member = JPAExpressions.selectOne()
            .from(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rp.seq),
                rpm.userSeq.eq(userSeq),
                rpm._deleted.isFalse
            )
        val author = JPAExpressions.selectOne()
            .from(rpp)
            .where(
                rpp.rollingPaperSeq.eq(rp.seq),
                rpp.authorUserSeq.eq(userSeq),
                rpp._deleted.isFalse
            )
        val block = JPAExpressions.selectOne()
            .from(ub)
            .where(
                ub._deleted.isFalse,
                ub.blockerUserSeq.eq(userSeq).and(ub.blockedUserSeq.eq(rp.userSeq))
                    .or(ub.blockerUserSeq.eq(rp.userSeq).and(ub.blockedUserSeq.eq(userSeq)))
            )
        val hidden = JPAExpressions.selectOne()
            .from(rph)
            .where(
                rph.rollingPaperSeq.eq(rp.seq),
                rph.userSeq.eq(userSeq),
                rph._deleted.isFalse
            )
        val authoredPersonal = rp.paperType.eq(PERSONAL)
            .and(rp.userSeq.ne(userSeq))
            .and(author.exists())
            .and(block.notExists())
            .and(hidden.notExists())
        return queryFactory.selectFrom(rp)
            .where(
                rp._deleted.isFalse,
                rp.paperType.eq(GROUP).and(member.exists()).or(authoredPersonal),
                index?.let { rp.seq.lt(it) }
            )
            .orderBy(rp.seq.desc())
            .limit(size.toLong())
            .fetch()
    }
}
