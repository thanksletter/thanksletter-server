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
        return queryFactory.selectFrom(usa)
            .where(
                usa.provider.eq(provider),
                usa.providerSubject.eq(providerSubject),
                usa._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveByUserSeq(userSeq: Long): UserSocialAccountJpaEntity? {
        return queryFactory.selectFrom(usa)
            .where(
                usa.userSeq.eq(userSeq),
                usa._deleted.isFalse
            )
            .orderBy(usa.seq.asc())
            .fetchFirst()
    }

    override fun findActiveByUserSeqs(userSeqs: List<Long>): List<UserSocialAccountJpaEntity> {
        if (userSeqs.isEmpty()) {
            return emptyList()
        }
        return queryFactory.selectFrom(usa)
            .where(
                usa.userSeq.`in`(userSeqs),
                usa._deleted.isFalse
            )
            .orderBy(usa.seq.asc())
            .fetch()
    }
}
