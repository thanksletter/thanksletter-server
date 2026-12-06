package com.thanksletter.storage.rdb.core.note.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.note.entity.QNoteDraftJpaEntity.noteDraftJpaEntity as nd
import jakarta.persistence.EntityManager
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteDraftCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : NoteDraftCommandRepository {

    companion object {
        private const val UPSERT_SQL = """
            INSERT INTO note_draft (user_seq, recipient_user_seq, content, signature, saved_at)
            VALUES (:userSeq, :recipientUserSeq, :content, :signature, :savedAt) AS draft
            ON DUPLICATE KEY UPDATE
                recipient_user_seq = draft.recipient_user_seq,
                content = draft.content,
                signature = draft.signature,
                saved_at = draft.saved_at,
                deleted = FALSE
        """
    }

    override fun upsertByUserSeq(
        userSeq: Long,
        recipientUserSeq: Long?,
        content: String,
        signature: String?,
        savedAt: LocalDateTime
    ) {
        entityManager.createNativeQuery(UPSERT_SQL)
            .setParameter("userSeq", userSeq)
            .setParameter("recipientUserSeq", recipientUserSeq)
            .setParameter("content", content)
            .setParameter("signature", signature)
            .setParameter("savedAt", savedAt)
            .executeUpdate()
    }

    override fun deleteByUserSeq(userSeq: Long): Long {
        return queryFactory.delete(nd)
            .where(nd.userSeq.eq(userSeq))
            .execute()
    }
}
