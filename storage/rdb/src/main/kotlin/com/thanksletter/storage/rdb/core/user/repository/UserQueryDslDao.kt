package com.thanksletter.storage.rdb.core.user.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity.userSocialAccountJpaEntity as usa
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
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

    override fun findActiveByUserSeq(userSeq: Long): UserJpaEntity? {
        val user = queryFactory.selectFrom(u)
            .where(
                u.seq.eq(userSeq),
                u._deleted.isFalse
            )
            .fetchOne()
        return user
    }

    override fun findActiveByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): UserJpaEntity? {
        val user = queryFactory.select(u)
            .from(usa)
            .join(u).on(u.seq.eq(usa.userSeq))
            .where(
                usa.provider.eq(provider),
                usa.providerSubject.eq(providerSubject),
                usa._deleted.isFalse,
                u._deleted.isFalse
            )
            .fetchOne()
        return user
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
