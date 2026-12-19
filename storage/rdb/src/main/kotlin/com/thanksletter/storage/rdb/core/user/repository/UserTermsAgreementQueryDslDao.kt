package com.thanksletter.storage.rdb.core.user.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.user.entity.QUserTermsAgreementJpaEntity.userTermsAgreementJpaEntity as uta
import com.thanksletter.storage.rdb.core.user.entity.UserTermsAgreementJpaEntity
import org.springframework.stereotype.Repository

@Repository
internal class UserTermsAgreementQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserTermsAgreementQueryRepository {

    override fun findAllByUserSeq(userSeq: Long): List<UserTermsAgreementJpaEntity> {
        return queryFactory.selectFrom(uta)
            .where(uta.userSeq.eq(userSeq))
            .fetch()
    }

    override fun existsByUserSeq(userSeq: Long): Boolean {
        val userTermsAgreement = queryFactory.select(uta.seq)
            .from(uta)
            .where(uta.userSeq.eq(userSeq))
            .fetchFirst()
        return userTermsAgreement != null
    }
}
