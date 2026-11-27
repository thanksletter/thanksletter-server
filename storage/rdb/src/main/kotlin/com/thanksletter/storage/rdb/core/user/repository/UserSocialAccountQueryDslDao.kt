package com.thanksletter.storage.rdb.core.user.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity.userSocialAccountJpaEntity as usa
import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity
import org.springframework.stereotype.Repository

@Repository
internal class UserSocialAccountQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserSocialAccountQueryRepository {

    override fun findActiveByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): UserSocialAccountJpaEntity? {
        val userSocialAccount = queryFactory.selectFrom(usa)
            .where(
                usa.provider.eq(provider),
                usa.providerSubject.eq(providerSubject),
                usa._deleted.isFalse
            )
            .fetchOne()
        return userSocialAccount
    }

    override fun findActiveByUserSeq(userSeq: Long): UserSocialAccountJpaEntity? {
        val userSocialAccount = queryFactory.selectFrom(usa)
            .where(
                usa.userSeq.eq(userSeq),
                usa._deleted.isFalse
            )
            .orderBy(usa.seq.asc())
            .fetchFirst()
        return userSocialAccount
    }
}
