package com.thanksletter.modules.lock.common

import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.AbstractPlatformTransactionManager
import org.springframework.transaction.support.DefaultTransactionStatus

class FakeTransactionManager : AbstractPlatformTransactionManager() {

    var startedCount = 0
        private set

    override fun doGetTransaction(): Any {
        return Any()
    }

    override fun doBegin(
        transaction: Any,
        definition: TransactionDefinition
    ) {
        startedCount++
    }

    override fun doCommit(status: DefaultTransactionStatus) {
    }

    override fun doRollback(status: DefaultTransactionStatus) {
    }
}
