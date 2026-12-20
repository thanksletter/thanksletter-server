package com.thanksletter.storage.rdb.core.user.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity.userSocialAccountJpaEntity as usa
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import org.springframework.stereotype.Repository

@Repository
internal class UserQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserQueryRepository {

    override fun existsActiveByUserSeq(userSeq: Long): Boolean {
        val user = queryFactory.select(u.seq)
            .from(u)
            .where(
                u.seq.eq(userSeq),
                u._deleted.isFalse
            )
            .fetchFirst()
        return user != null
    }

    override fun existsByUid(uid: String): Boolean {
        val user = queryFactory.select(u.seq)
            .from(u)
            .where(u.uid.eq(uid))
            .fetchFirst()
        return user != null
    }

    override fun findActiveByUid(uid: String): UserJpaEntity? {
        return queryFactory.selectFrom(u)
            .where(
                u.uid.eq(uid),
                u._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveByUserSeqForUpdate(userSeq: Long): UserJpaEntity? {
        return queryFactory.selectFrom(u)
            .where(u.seq.eq(userSeq), u._deleted.isFalse)
            .setLockMode(PESSIMISTIC_WRITE)
            .fetchOne()
    }

    override fun findActiveByUserSeq(userSeq: Long): UserJpaEntity? {
        return queryFactory.selectFrom(u)
            .where(
                u.seq.eq(userSeq),
                u._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveByUserSeqs(userSeqs: Collection<Long>): List<UserJpaEntity> {
        if (userSeqs.isEmpty()) {
            return emptyList()
        }
        return queryFactory.selectFrom(u)
            .where(
                u.seq.`in`(userSeqs),
                u._deleted.isFalse
            )
            .fetch()
    }

    override fun findActiveByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): UserJpaEntity? {
        return queryFactory.select(u)
            .from(usa)
            .join(u).on(u.seq.eq(usa.userSeq))
            .where(
                usa.provider.eq(provider),
                usa.providerSubject.eq(providerSubject),
                usa._deleted.isFalse,
                u._deleted.isFalse
            )
            .fetchOne()
    }

    override fun existsDeletedByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): Boolean {
        val deletedSocialAccountSeq = queryFactory.select(usa.seq)
            .from(usa)
            .join(u).on(u.seq.eq(usa.userSeq))
            .where(
                usa.provider.eq(provider),
                usa.providerSubject.eq(providerSubject),
                usa._deleted.isTrue.or(u._deleted.isTrue)
            )
            .fetchFirst()
        return deletedSocialAccountSeq != null
    }
}
