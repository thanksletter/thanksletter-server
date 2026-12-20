package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperMemberJpaEntity.rollingPaperMemberJpaEntity as rpm
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperMemberCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : RollingPaperMemberCommandRepository {

    override fun save(rollingPaperMember: RollingPaperMemberJpaEntity): RollingPaperMemberJpaEntity {
        entityManager.persist(rollingPaperMember)
        return rollingPaperMember
    }

    override fun rejoinLeftMemberByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): Long {
        return queryFactory.update(rpm)
            .set(rpm._deleted, false)
            .where(
                rpm.rollingPaperSeq.eq(rollingPaperSeq),
                rpm.userSeq.eq(userSeq),
                rpm._removedByOwner.isFalse
            )
            .execute()
    }
}
