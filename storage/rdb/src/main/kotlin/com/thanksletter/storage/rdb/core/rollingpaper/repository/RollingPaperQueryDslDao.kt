package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.OPEN
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperMemberJpaEntity.rollingPaperMemberJpaEntity as rpm
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItJpaEntity.rollingPaperPostItJpaEntity as rpp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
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

    override fun findByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity? {
        return queryFactory.selectFrom(rp)
            .where(rp.rollingPaperId.eq(rollingPaperId))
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
        val joinedGroups = findActiveJoinedGroups(
            userSeq = userSeq,
            index = index,
            size = size
        )
        val authoredPersonals = findActiveAuthoredPersonals(
            userSeq = userSeq,
            index = index,
            size = size
        )
        return (joinedGroups + authoredPersonals)
            .sortedByDescending { it.seq }
            .take(size)
    }

    private fun findActiveJoinedGroups(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<RollingPaperJpaEntity> {
        return queryFactory.select(rp)
            .from(rpm)
            .join(rp).on(rp.seq.eq(rpm.rollingPaperSeq))
            .where(
                rpm.userSeq.eq(userSeq),
                rpm._deleted.isFalse,
                rp.paperType.eq(GROUP),
                rp._deleted.isFalse,
                index?.let { rp.seq.lt(it) }
            )
            .orderBy(rp.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    private fun findActiveAuthoredPersonals(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<RollingPaperJpaEntity> {
        val authoredRollingPaperSeqs = JPAExpressions.select(rpp.rollingPaperSeq)
            .from(rpp)
            .where(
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
        val deletedFriend = JPAExpressions.selectOne()
            .from(f)
            .where(
                f._deleted.isTrue,
                f.source.eq(userSeq).and(f.target.eq(rp.userSeq))
                    .or(f.source.eq(rp.userSeq).and(f.target.eq(userSeq)))
            )
        val member = JPAExpressions.selectOne()
            .from(rpm)
            .where(
                rpm.rollingPaperSeq.eq(rp.seq),
                rpm.userSeq.eq(userSeq),
                rpm._deleted.isFalse
            )
        return queryFactory.selectFrom(rp)
            .where(
                rp.seq.`in`(authoredRollingPaperSeqs),
                rp.paperType.eq(PERSONAL),
                rp.userSeq.ne(userSeq),
                rp._linkStatus.eq(OPEN),
                rp._deleted.isFalse,
                block.notExists(),
                deletedFriend.notExists(),
                member.exists(),
                index?.let { rp.seq.lt(it) }
            )
            .orderBy(rp.seq.desc())
            .limit(size.toLong())
            .fetch()
    }
}
