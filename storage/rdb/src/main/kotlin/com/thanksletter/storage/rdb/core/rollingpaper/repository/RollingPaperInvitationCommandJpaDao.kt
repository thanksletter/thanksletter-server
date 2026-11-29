package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationStatus.PENDING
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperInvitationCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperInvitationCommandRepository {

    companion object {
        private const val INSERT_IGNORING_DUPLICATE_SQL = "INSERT IGNORE INTO rolling_paper_invitation (rolling_paper_seq, inviter_user_seq, invitee_user_seq, status) VALUES (:rollingPaperSeq, :inviterUserSeq, :inviteeUserSeq, :status)"
        private const val INSERTED_ROW_COUNT = 1
    }

    override fun insertIgnoringDuplicate(
        rollingPaperSeq: Long,
        inviterUserSeq: Long,
        inviteeUserSeq: Long
    ): Boolean {
        val insertedRowCount = entityManager.createNativeQuery(INSERT_IGNORING_DUPLICATE_SQL)
            .setParameter("rollingPaperSeq", rollingPaperSeq)
            .setParameter("inviterUserSeq", inviterUserSeq)
            .setParameter("inviteeUserSeq", inviteeUserSeq)
            .setParameter("status", PENDING.name)
            .executeUpdate()
        return insertedRowCount == INSERTED_ROW_COUNT
    }
}
