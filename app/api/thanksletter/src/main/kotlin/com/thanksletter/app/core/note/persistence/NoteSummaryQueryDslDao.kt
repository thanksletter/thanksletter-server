package com.thanksletter.app.core.note.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import com.thanksletter.domain.note.NotePreview.CONTENT_HEAD_MAX_LENGTH
import com.thanksletter.storage.rdb.core.note.entity.QNoteDraftJpaEntity.noteDraftJpaEntity as nd
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NoteSummaryQueryRepository {

    override fun findReceivedByRecipientUserSeqAndCursor(
        recipientUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteReceivedSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                NoteReceivedSummaryDto::class.java,
                n.seq,
                n.senderUserSeq,
                u._nickname,
                n.content.substring(0, CONTENT_HEAD_MAX_LENGTH),
                n._createdAt,
                n._readAt
            )
        )
            .from(n)
            .leftJoin(u).on(
                u.seq.eq(n.senderUserSeq),
                u._deleted.isFalse
            )
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(recipientUserSeq),
                ub.blockedUserSeq.eq(n.senderUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.isNull,
                n._recipientDeletedAt.isNull,
                ub.seq.isNull,
                index?.let { n.seq.lt(it) }
            )
            .orderBy(n.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findReceivedDetailByNoteSeqAndRecipientUserSeq(
        noteSeq: Long,
        recipientUserSeq: Long
    ): NoteReceivedDetailDto? {
        return queryFactory.select(
            Projections.constructor(
                NoteReceivedDetailDto::class.java,
                n.seq,
                n.senderUserSeq,
                u._nickname,
                n.content,
                n.signature,
                n._createdAt,
                n._readAt
            )
        )
            .from(n)
            .leftJoin(u).on(
                u.seq.eq(n.senderUserSeq),
                u._deleted.isFalse
            )
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(recipientUserSeq),
                ub.blockedUserSeq.eq(n.senderUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.seq.eq(noteSeq),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientDeletedAt.isNull,
                ub.seq.isNull
            )
            .fetchOne()
    }

    override fun findVisibleReceivedSeqsByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(recipientUserSeq),
                ub.blockedUserSeq.eq(n.senderUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.isNull.or(n._recipientTrashedAt.gt(trashedAfter)),
                n._recipientDeletedAt.isNull,
                ub.seq.isNull
            )
            .fetch()
    }

    override fun findTrashOrDeletedSeqsByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(recipientUserSeq),
                ub.blockedUserSeq.eq(n.senderUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.seq.`in`(noteSeqs),
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.gt(trashedAfter).and(n._recipientDeletedAt.isNull)
                    .or(n._recipientDeletedAt.isNotNull),
                ub.seq.isNull
            )
            .fetch()
    }

    override fun findSentBySenderUserSeqAndCursor(
        senderUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteSentSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                NoteSentSummaryDto::class.java,
                n.seq,
                n.recipientUserSeq,
                u._nickname,
                n.content.substring(0, CONTENT_HEAD_MAX_LENGTH),
                n._createdAt,
                n._readAt
            )
        )
            .from(n)
            .leftJoin(u).on(
                u.seq.eq(n.recipientUserSeq),
                u._deleted.isFalse
            )
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(senderUserSeq),
                ub.blockedUserSeq.eq(n.recipientUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                ub.seq.isNull,
                index?.let { n.seq.lt(it) }
            )
            .orderBy(n.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findTrashByRecipientUserSeqAndTrashedAfterAndCursor(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        index: Long?,
        size: Int
    ): List<NoteTrashSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                NoteTrashSummaryDto::class.java,
                n.seq,
                n.senderUserSeq,
                u._nickname,
                n.content.substring(0, CONTENT_HEAD_MAX_LENGTH),
                n._createdAt,
                n._recipientTrashedAt
            )
        )
            .from(n)
            .leftJoin(u).on(
                u.seq.eq(n.senderUserSeq),
                u._deleted.isFalse
            )
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(recipientUserSeq),
                ub.blockedUserSeq.eq(n.senderUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.gt(trashedAfter),
                n._recipientDeletedAt.isNull,
                ub.seq.isNull,
                index?.let { n.seq.lt(it) }
            )
            .orderBy(n.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findDraftByUserSeq(userSeq: Long): NoteDraftDto? {
        return queryFactory.select(
            Projections.constructor(
                NoteDraftDto::class.java,
                nd.recipientUserSeq,
                u._nickname,
                nd.content,
                nd.signature,
                nd.savedAt
            )
        )
            .from(nd)
            .leftJoin(u).on(
                u.seq.eq(nd.recipientUserSeq),
                u._deleted.isFalse
            )
            .where(
                nd.userSeq.eq(userSeq),
                nd._deleted.isFalse
            )
            .fetchOne()
    }
}
