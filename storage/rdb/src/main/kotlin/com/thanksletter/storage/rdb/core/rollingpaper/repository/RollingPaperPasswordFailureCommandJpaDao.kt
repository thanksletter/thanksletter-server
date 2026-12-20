package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPasswordFailureJpaEntity.rollingPaperPasswordFailureJpaEntity as rppf
import jakarta.persistence.EntityManager
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPasswordFailureCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : RollingPaperPasswordFailureCommandRepository {

    companion object {
        private const val INCREASE_FAILED_ATTEMPT_COUNT_SQL = "INSERT INTO rolling_paper_password_failure (rolling_paper_seq, user_seq, failed_attempt_count) VALUES (:rollingPaperSeq, :userSeq, 1) ON DUPLICATE KEY UPDATE failed_attempt_count = IF(locked_until IS NULL OR locked_until <= :failedAt, failed_attempt_count + 1, failed_attempt_count), last_modified_at = :failedAt"
    }

    override fun increaseFailedAttemptCountByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long,
        failedAt: LocalDateTime
    ) {
        entityManager.createNativeQuery(INCREASE_FAILED_ATTEMPT_COUNT_SQL)
            .setParameter("rollingPaperSeq", rollingPaperSeq)
            .setParameter("userSeq", userSeq)
            .setParameter("failedAt", failedAt)
            .executeUpdate()
    }

    override fun lockByRollingPaperSeqAndUserSeqAndMaxFailedAttempts(
        rollingPaperSeq: Long,
        userSeq: Long,
        maxFailedAttempts: Int,
        lockedUntil: LocalDateTime,
        lockedAt: LocalDateTime
    ): Long {
        return queryFactory.update(rppf)
            .set(rppf._lockedUntil, lockedUntil)
            .set(rppf._failedAttemptCount, 0)
            .set(rppf._lastModifiedAt, lockedAt)
            .where(
                rppf.rollingPaperSeq.eq(rollingPaperSeq),
                rppf.userSeq.eq(userSeq),
                rppf._failedAttemptCount.goe(maxFailedAttempts)
            )
            .execute()
    }

    override fun updateLockedAttemptAtByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long,
        attemptedAt: LocalDateTime
    ): Long {
        return queryFactory.update(rppf)
            .set(rppf._lastModifiedAt, attemptedAt)
            .where(
                rppf.rollingPaperSeq.eq(rollingPaperSeq),
                rppf.userSeq.eq(userSeq),
                rppf._lockedUntil.gt(attemptedAt)
            )
            .execute()
    }

    override fun resetFailedAttemptCountByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long,
        resetAt: LocalDateTime
    ): Long {
        return queryFactory.update(rppf)
            .set(rppf._failedAttemptCount, 0)
            .set(rppf._lastModifiedAt, resetAt)
            .where(
                rppf.rollingPaperSeq.eq(rollingPaperSeq),
                rppf.userSeq.eq(userSeq),
                rppf._failedAttemptCount.gt(0)
            )
            .execute()
    }
}
