package com.thanksletter.storage.rdb.core.shorturl.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.shorturl.entity.QShortUrlJpaEntity.shortUrlJpaEntity as su
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlJpaEntity
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType
import org.springframework.stereotype.Repository

@Repository
internal class ShortUrlQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : ShortUrlQueryRepository {

    override fun findActiveByCode(code: String): ShortUrlJpaEntity? {
        val shortUrl = queryFactory.selectFrom(su)
            .where(
                su.code.eq(code),
                su._deleted.isFalse
            )
            .fetchOne()
        return shortUrl
    }

    override fun findByTargetTypeAndTargetToken(
        targetType: ShortUrlTargetType,
        targetToken: String
    ): ShortUrlJpaEntity? {
        val shortUrl = queryFactory.selectFrom(su)
            .where(
                su.targetType.eq(targetType),
                su.targetToken.eq(targetToken)
            )
            .fetchOne()
        return shortUrl
    }
}
