package com.thanksletter.app.core.guestnote.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteSentSummaryDto
import com.thanksletter.domain.note.NotePreview.CONTENT_HEAD_MAX_LENGTH
import com.thanksletter.storage.rdb.core.guestnote.entity.QGuestNoteJpaEntity.guestNoteJpaEntity as g
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : GuestNoteSummaryQueryRepository {

    override fun findSentBySenderUserSeqAndCursor(
        senderUserSeq: Long,
        index: Long?,
        size: Int,
        now: LocalDateTime
    ): List<GuestNoteSentSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                GuestNoteSentSummaryDto::class.java,
                g.seq,
                g.linkToken,
                g.content.substring(0, CONTENT_HEAD_MAX_LENGTH),
                g._createdAt,
                g.expiresAt
            )
        )
            .from(g)
            .where(
                g.senderUserSeq.eq(senderUserSeq),
                g._deleted.isFalse,
                g._acceptedAt.isNull,
                g.expiresAt.gt(now),
                index?.let { g.seq.lt(it) }
            )
            .orderBy(g.seq.desc())
            .limit(size.toLong())
            .fetch()
    }
}
