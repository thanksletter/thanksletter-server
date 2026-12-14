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
            INSERT INTO note_draft (user_seq, draft_id, recipient_user_seq, content, signature, saved_at)
            VALUES (:userSeq, :draftId, :recipientUserSeq, :content, :signature, :savedAt) AS draft
            ON DUPLICATE KEY UPDATE
                draft_id = draft.draft_id,
                recipient_user_seq = draft.recipient_user_seq,
                content = draft.content,
                signature = draft.signature,
                saved_at = draft.saved_at
        """
    }

    override fun upsertByUserSeq(
        userSeq: Long,
        draftId: String,
        recipientUserSeq: Long?,
        content: String,
        signature: String?,
        savedAt: LocalDateTime
    ) {
        entityManager.createNativeQuery(UPSERT_SQL)
            .setParameter("userSeq", userSeq)
            .setParameter("draftId", draftId)
            .setParameter("recipientUserSeq", recipientUserSeq)
            .setParameter("content", content)
            .setParameter("signature", signature)
            .setParameter("savedAt", savedAt)
            .executeUpdate()
    }

    override fun deleteByUserSeqAndDraftId(
        userSeq: Long,
        draftId: String
    ): Long {
        return queryFactory.delete(nd)
            .where(nd.userSeq.eq(userSeq), nd.draftId.eq(draftId))
            .execute()
    }

    override fun deleteBySeqs(noteDraftSeqs: List<Long>): Long {
        return queryFactory.delete(nd)
            .where(nd.seq.`in`(noteDraftSeqs))
            .execute()
    }
}
