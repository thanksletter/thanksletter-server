package com.thanksletter.app.core.note.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import com.thanksletter.storage.rdb.core.note.entity.QNoteDraftJpaEntity.noteDraftJpaEntity as nd
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import java.time.LocalDateTime
import org.springframework.stereotype.Repository

@Repository
internal class NoteDraftDetailQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : NoteDraftDetailQueryRepository {

    override fun findByUserSeqAndSavedAfter(
        userSeq: Long,
        savedAfter: LocalDateTime
    ): NoteDraftDto? {
        return queryFactory.select(
            Projections.constructor(
                NoteDraftDto::class.java,
                nd.seq,
                nd.draftId,
                u.seq,
                u._nickname,
                nd.content,
                nd.signature,
                nd.savedAt
            )
        )
            .from(nd)
            .leftJoin(f).on(
                f.source.eq(nd.userSeq),
                f.target.eq(nd.recipientUserSeq),
                f._deleted.isFalse
            )
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(nd.userSeq),
                ub.blockedUserSeq.eq(nd.recipientUserSeq),
                ub._deleted.isFalse
            )
            .leftJoin(u).on(
                u.seq.eq(f.target),
                u._deleted.isFalse,
                ub.seq.isNull
            )
            .where(
                nd.userSeq.eq(userSeq),
                nd.savedAt.gt(savedAfter)
            )
            .orderBy(nd.savedAt.desc(), nd.seq.desc())
            .limit(1)
            .fetchOne()
    }
}
