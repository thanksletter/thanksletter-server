package com.thanksletter.app.core.user.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.JPQLQuery
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.user.persistence.dto.UserStatsDto
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItJpaEntity.rollingPaperPostItJpaEntity as rpp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity.Companion.ANONYMOUS_AUTHOR_NAME
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import org.springframework.stereotype.Repository

@Repository
internal class UserStatsQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserStatsQueryRepository {

    override fun findByUserSeq(userSeq: Long): UserStatsDto {
        val me = QUserJpaEntity("me")
        return queryFactory.select(
            Projections.constructor(
                UserStatsDto::class.java,
                countReceivedNotes(userSeq = userSeq),
                countSentNotes(userSeq = userSeq),
                countFriends(userSeq = userSeq),
                countPersonalRollingPaperPostIts(userSeq = userSeq),
                countOwnedRollingPapers(userSeq = userSeq)
            )
        )
            .from(me)
            .where(me.seq.eq(userSeq))
            .fetchOne()
            ?: UserStatsDto(
                receivedNoteCount = 0L,
                sentNoteCount = 0L,
                friendCount = 0L,
                postItCount = 0L,
                rollingPaperCount = 0L
            )
    }

    private fun countReceivedNotes(userSeq: Long): JPQLQuery<Long> {
        return JPAExpressions.select(n.count())
            .from(n)
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(userSeq),
                ub.blockedUserSeq.eq(n.senderUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.recipientUserSeq.eq(userSeq),
                n._deleted.isFalse,
                n._recipientTrashedAt.isNull,
                n._recipientDeletedAt.isNull,
                n._reportedAt.isNull,
                ub.seq.isNull
            )
    }

    private fun countSentNotes(userSeq: Long): JPQLQuery<Long> {
        return JPAExpressions.select(n.count())
            .from(n)
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(userSeq),
                ub.blockedUserSeq.eq(n.recipientUserSeq),
                ub._deleted.isFalse
            )
            .where(
                n.senderUserSeq.eq(userSeq),
                n._deleted.isFalse,
                n._senderTrashedAt.isNull,
                n._senderDeletedAt.isNull,
                ub.seq.isNull
            )
    }

    private fun countFriends(userSeq: Long): JPQLQuery<Long> {
        return JPAExpressions.select(f.count())
            .from(f)
            .join(u).on(u.seq.eq(f.target))
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(userSeq),
                ub.blockedUserSeq.eq(f.target),
                ub._deleted.isFalse
            )
            .where(
                f.source.eq(userSeq),
                f._deleted.isFalse,
                u._deleted.isFalse,
                ub.seq.isNull
            )
    }

    private fun countPersonalRollingPaperPostIts(userSeq: Long): JPQLQuery<Long> {
        return JPAExpressions.select(rpp.count())
            .from(rpp)
            .join(rp).on(rp.seq.eq(rpp.rollingPaperSeq))
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(userSeq),
                ub.blockedUserSeq.eq(rpp.authorUserSeq),
                ub._deleted.isFalse
            )
            .where(
                rp.userSeq.eq(userSeq),
                rp.paperType.eq(PERSONAL),
                rp._deleted.isFalse,
                rpp._deleted.isFalse,
                rpp.hiddenAt.isNull,
                ub.seq.isNull.or(rpp.authorName.eq(ANONYMOUS_AUTHOR_NAME))
            )
    }

    private fun countOwnedRollingPapers(userSeq: Long): JPQLQuery<Long> {
        return JPAExpressions.select(rp.count())
            .from(rp)
            .where(
                rp.userSeq.eq(userSeq),
                rp._deleted.isFalse
            )
    }
}
