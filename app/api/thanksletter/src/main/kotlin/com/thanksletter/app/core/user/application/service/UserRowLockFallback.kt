package com.thanksletter.app.core.user.application.service

import com.thanksletter.modules.lock.LockFallback
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.user.repository.UserCommandRepository
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate

@Component
class UserRowLockFallback(
    private val userCommandRepository: UserCommandRepository,
    private val transactionTemplate: TransactionTemplate
) : LockFallback {

    override fun execute(
        keyValues: List<Any>,
        task: () -> Any?
    ): Any? {
        val userSeq = keyValues.single() as Long
        return transactionTemplate.execute {
            lockUser(userSeq = userSeq)
            task()
        }
    }

    private fun lockUser(userSeq: Long) {
        try {
            userCommandRepository.lockWithoutWaitByUserSeq(userSeq = userSeq)
        } catch (ex: PessimisticLockingFailureException) {
            throw LockTypeException(
                message = "같은 사용자의 요청을 이미 처리하고 있습니다.",
                cause = ex
            )
        }
    }
}
