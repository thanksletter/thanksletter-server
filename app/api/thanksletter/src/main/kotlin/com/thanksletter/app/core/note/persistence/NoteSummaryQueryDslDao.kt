package com.thanksletter.app.core.note.persistence

import com.querydsl.core.types.Projections
import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.core.types.dsl.DateTimePath
import com.querydsl.core.types.dsl.NumberPath
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.note.NotePreview.CONTENT_HEAD_MAX_LENGTH
import com.thanksletter.storage.rdb.core.image.entity.QImageJpaEntity.imageJpaEntity as i
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NoteSummaryQueryRepository {

    companion object {
        private val recipient = QUserJpaEntity("recipient")
    }

    override fun findReceivedByRecipientUserSeqAndCursor(
        recipientUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteReceivedSummaryDto> {
        return findReceivedSummaries(
            recipientUserSeq = recipientUserSeq,
            index = index,
            size = size,
            keywordCondition = null
        )
    }

    override fun findReceivedByRecipientUserSeqAndKeywordAndCursor(
        recipientUserSeq: Long,
        keyword: String,
        index: Long?,
        size: Int
    ): List<NoteReceivedSummaryDto> {
        return findReceivedSummaries(
            recipientUserSeq = recipientUserSeq,
            index = index,
            size = size,
            keywordCondition = containsKeyword(keyword = keyword)
        )
    }

    override fun countUnreadReceivedByRecipientUserSeq(recipientUserSeq: Long): Long {
        return queryFactory.select(n.seq.count())
            .from(n)
            .where(
                n.recipientUserSeq.eq(recipientUserSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.isNull,
                n._recipientDeletedAt.isNull,
                n._reportedAt.isNull,
                n._readAt.isNull,
                existsBlock(blockerUserSeq = recipientUserSeq, blockedUserSeq = n.senderUserSeq).not()
            )
            .fetchOne() ?: 0L
    }

    override fun findReceivedDetailByNoteSeqAndRecipientUserSeq(
        noteSeq: Long,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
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
                n._recipientTrashedAt.isNull.or(n._recipientTrashedAt.gt(trashedAfter)),
                n._recipientDeletedAt.isNull,
                n._reportedAt.isNull,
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
                n._reportedAt.isNull,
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
                n._reportedAt.isNull,
                ub.seq.isNull
            )
            .fetch()
    }

    override fun findVisibleSentSeqsByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(senderUserSeq),
                ub.blockedUserSeq.eq(n.recipientUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.seq.`in`(noteSeqs),
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.isNull.or(n._senderTrashedAt.gt(trashedAfter)),
                n._senderDeletedAt.isNull,
                ub.seq.isNull
            )
            .fetch()
    }

    override fun findTrashOrDeletedSeqsByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): List<Long> {
        return queryFactory.select(n.seq)
            .from(n)
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(senderUserSeq),
                ub.blockedUserSeq.eq(n.recipientUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.seq.`in`(noteSeqs),
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.gt(trashedAfter).and(n._senderDeletedAt.isNull)
                    .or(n._senderDeletedAt.isNotNull),
                ub.seq.isNull
            )
            .fetch()
    }

    override fun findSentBySenderUserSeqAndCursor(
        senderUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteSentSummaryDto> {
        return findSentSummaries(
            senderUserSeq = senderUserSeq,
            index = index,
            size = size,
            keywordCondition = null
        )
    }

    override fun findSentBySenderUserSeqAndKeywordAndCursor(
        senderUserSeq: Long,
        keyword: String,
        index: Long?,
        size: Int
    ): List<NoteSentSummaryDto> {
        return findSentSummaries(
            senderUserSeq = senderUserSeq,
            index = index,
            size = size,
            keywordCondition = containsKeyword(keyword = keyword)
        )
    }

    override fun findSentDetailByNoteSeqAndSenderUserSeq(
        noteSeq: Long,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): NoteSentDetailDto? {
        return queryFactory.select(
            Projections.constructor(
                NoteSentDetailDto::class.java,
                n.seq,
                n.recipientUserSeq,
                u._nickname,
                n.content,
                n.signature,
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
                n.seq.eq(noteSeq),
                n.senderUserSeq.eq(senderUserSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.isNull.or(n._senderTrashedAt.gt(trashedAfter)),
                n._senderDeletedAt.isNull,
                ub.seq.isNull
            )
            .fetchOne()
    }

    override fun countTrashByRecipientUserSeqAndTrashedAfter(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
    ): Long {
        return countTrash(condition = visibleReceivedTrash(recipientUserSeq = recipientUserSeq, trashedAfter = trashedAfter))
    }

    override fun findTrashByRecipientUserSeqAndTrashedAfterAndCursor(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        index: Long?,
        size: Int
    ): List<NoteTrashSummaryDto> {
        return findTrash(
            condition = visibleReceivedTrash(recipientUserSeq = recipientUserSeq, trashedAfter = trashedAfter),
            trashedAt = n._recipientTrashedAt,
            index = index,
            size = size
        )
    }

    override fun countTrashBySenderUserSeqAndTrashedAfter(
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): Long {
        return countTrash(condition = visibleSentTrash(senderUserSeq = senderUserSeq, trashedAfter = trashedAfter))
    }

    override fun findTrashBySenderUserSeqAndTrashedAfterAndCursor(
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        index: Long?,
        size: Int
    ): List<NoteTrashSummaryDto> {
        return findTrash(
            condition = visibleSentTrash(senderUserSeq = senderUserSeq, trashedAfter = trashedAfter),
            trashedAt = n._senderTrashedAt,
            index = index,
            size = size
        )
    }

    private fun findReceivedSummaries(
        recipientUserSeq: Long,
        index: Long?,
        size: Int,
        keywordCondition: BooleanExpression?
    ): List<NoteReceivedSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                NoteReceivedSummaryDto::class.java,
                n.seq,
                n.senderUserSeq,
                u._nickname,
                n.content.substring(0, CONTENT_HEAD_MAX_LENGTH),
                JPAExpressions.selectOne()
                    .from(i)
                    .where(
                        i.imageType.eq(NOTE),
                        i.targetSeq.eq(n.seq),
                        i._deleted.isFalse
                    )
                    .exists(),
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
                n._reportedAt.isNull,
                ub.seq.isNull,
                keywordCondition,
                index?.let { n.seq.lt(it) }
            )
            .orderBy(n.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    private fun findSentSummaries(
        senderUserSeq: Long,
        index: Long?,
        size: Int,
        keywordCondition: BooleanExpression?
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
                n._senderTrashedAt.isNull,
                n._senderDeletedAt.isNull,
                ub.seq.isNull,
                keywordCondition,
                index?.let { n.seq.lt(it) }
            )
            .orderBy(n.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    private fun containsKeyword(keyword: String): BooleanExpression {
        return n.content.contains(keyword)
            .or(u._nickname.contains(keyword))
            .or(n.signature.contains(keyword))
    }

    private fun countTrash(condition: BooleanExpression): Long {
        return queryFactory.select(n.seq.count())
            .from(n)
            .where(condition)
            .fetchOne() ?: 0L
    }

    private fun findTrash(
        condition: BooleanExpression,
        trashedAt: DateTimePath<LocalDateTime>,
        index: Long?,
        size: Int
    ): List<NoteTrashSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                NoteTrashSummaryDto::class.java,
                n.seq,
                n.senderUserSeq,
                u._nickname,
                n.recipientUserSeq,
                recipient._nickname,
                n.content.substring(0, CONTENT_HEAD_MAX_LENGTH),
                n._createdAt,
                trashedAt
            )
        )
            .from(n)
            .leftJoin(u).on(
                u.seq.eq(n.senderUserSeq),
                u._deleted.isFalse
            )
            .leftJoin(recipient).on(
                recipient.seq.eq(n.recipientUserSeq),
                recipient._deleted.isFalse
            )
            .where(
                condition,
                index?.let { n.seq.lt(it) }
            )
            .orderBy(n.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    private fun visibleReceivedTrash(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
    ): BooleanExpression {
        return n.recipientUserSeq.eq(recipientUserSeq)
            .and(n._deleted.isFalse)
            .and(n._recipientTrashedAt.gt(trashedAfter))
            .and(n._recipientDeletedAt.isNull)
            .and(n._reportedAt.isNull)
            .and(existsBlock(blockerUserSeq = recipientUserSeq, blockedUserSeq = n.senderUserSeq).not())
    }

    private fun visibleSentTrash(
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): BooleanExpression {
        return n.senderUserSeq.eq(senderUserSeq)
            .and(n._deleted.isFalse)
            .and(n._senderTrashedAt.gt(trashedAfter))
            .and(n._senderDeletedAt.isNull)
            .and(existsBlock(blockerUserSeq = senderUserSeq, blockedUserSeq = n.recipientUserSeq).not())
    }

    private fun existsBlock(
        blockerUserSeq: Long,
        blockedUserSeq: NumberPath<Long>
    ): BooleanExpression {
        return JPAExpressions.selectOne()
            .from(ub)
            .where(
                ub.blockerUserSeq.eq(blockerUserSeq),
                ub.blockedUserSeq.eq(blockedUserSeq),
                ub._deleted.isFalse
            )
            .exists()
    }
}
