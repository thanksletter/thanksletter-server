package com.thanksletter.app.core.user.persistence

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.user.persistence.dto.UserStatsDto
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import com.thanksletter.storage.rdb.core.note.entity.QNoteJpaEntity.noteJpaEntity as n
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperJpaEntity.rollingPaperJpaEntity as rp
import com.thanksletter.storage.rdb.core.rollingpaper.entity.QRollingPaperPostItJpaEntity.rollingPaperPostItJpaEntity as rpp
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import org.springframework.stereotype.Repository

@Repository
internal class UserStatsQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserStatsQueryRepository {

    override fun findByUserSeq(userSeq: Long): UserStatsDto {
        return UserStatsDto(
            receivedNoteCount = countReceivedNotes(userSeq = userSeq),
            sentNoteCount = countSentNotes(userSeq = userSeq),
            friendCount = countFriends(userSeq = userSeq),
            postItCount = countPersonalRollingPaperPostIts(userSeq = userSeq),
            rollingPaperCount = countOwnedRollingPapers(userSeq = userSeq)
        )
    }

    private fun countReceivedNotes(userSeq: Long): Long {
        return queryFactory.select(n.count())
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
            .fetchOne() ?: 0L
    }

    private fun countSentNotes(userSeq: Long): Long {
        return queryFactory.select(n.count())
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
            .fetchOne() ?: 0L
    }

    private fun countFriends(userSeq: Long): Long {
        return queryFactory.select(f.count())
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
            .fetchOne() ?: 0L
    }

    private fun countPersonalRollingPaperPostIts(userSeq: Long): Long {
        return queryFactory.select(rpp.count())
            .from(rpp)
            .join(rp).on(rp.seq.eq(rpp.rollingPaperSeq))
            .where(
                rp.userSeq.eq(userSeq),
                rp.paperType.eq(PERSONAL),
                rp._deleted.isFalse,
                rpp._deleted.isFalse,
                rpp.hiddenAt.isNull
            )
            .fetchOne() ?: 0L
    }

    private fun countOwnedRollingPapers(userSeq: Long): Long {
        return queryFactory.select(rp.count())
            .from(rp)
            .where(
                rp.userSeq.eq(userSeq),
                rp._deleted.isFalse
            )
            .fetchOne() ?: 0L
    }
}
