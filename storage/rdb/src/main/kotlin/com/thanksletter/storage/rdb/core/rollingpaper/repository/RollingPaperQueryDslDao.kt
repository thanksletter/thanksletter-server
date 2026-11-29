package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperMemberJpaEntity.rollingPaperMemberJpaEntity as rpm
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.GROUP
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.PERSONAL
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

    override fun findActiveGroupsByMemberUserSeqAndCursor(
        memberUserSeq: Long,
        index: Long?,
        size: Int
    ): List<RollingPaperJpaEntity> {
        return queryFactory.selectFrom(rp)
            .join(rpm).on(rpm.rollingPaperSeq.eq(rp.seq))
            .where(
                rpm.userSeq.eq(memberUserSeq),
                rpm._deleted.isFalse,
                rp.paperType.eq(GROUP),
                rp._deleted.isFalse,
                index?.let { rp.seq.lt(it) }
            )
            .orderBy(rp.seq.desc())
            .limit(size.toLong())
            .fetch()
    }
}
