package com.thanksletter.app.core.guestnote.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteTransferDto
import com.thanksletter.storage.rdb.core.guestnote.entity.QGuestNoteJpaEntity.guestNoteJpaEntity as g
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteTransferQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : GuestNoteTransferQueryRepository {

    override fun findByGuestNoteSeq(guestNoteSeq: Long): GuestNoteTransferDto? {
        return queryFactory.select(
            Projections.constructor(
                GuestNoteTransferDto::class.java,
                g.seq,
                g.senderUserSeq,
                g.content,
                g.signature,
                g._createdAt,
                g._acceptedUserSeq,
                g._acceptedNoteSeq
            )
        )
            .from(g)
            .where(
                g.seq.eq(guestNoteSeq),
                g._deleted.isFalse
            )
            .fetchOne()
    }
}
