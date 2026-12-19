package com.thanksletter.app.core.guestnote.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.storage.rdb.core.guestnote.entity.QGuestNoteJpaEntity.guestNoteJpaEntity as g
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import org.springframework.stereotype.Repository

@Repository
internal class GuestNoteOpenQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : GuestNoteOpenQueryRepository {

    override fun findByLinkToken(linkToken: String): GuestNoteOpenDto? {
        return queryFactory.select(
            Projections.constructor(
                GuestNoteOpenDto::class.java,
                g.seq,
                g.senderUserSeq,
                u._nickname,
                g.content,
                g.signature,
                g.passwordHash,
                g._failedAttemptCount,
                g._lockedUntil,
                g._createdAt,
                g.expiresAt,
                g._acceptedNoteSeq
            )
        )
            .from(g)
            .leftJoin(u).on(
                u.seq.eq(g.senderUserSeq),
                u._deleted.isFalse
            )
            .where(
                g.linkToken.eq(linkToken),
                g._deleted.isFalse
            )
            .fetchOne()
    }
}
