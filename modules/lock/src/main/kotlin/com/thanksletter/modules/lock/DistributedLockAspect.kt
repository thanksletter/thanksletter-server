package com.thanksletter.modules.lock

import com.thanksletter.modules.api.log.ExceptionSummary.summarize
import com.thanksletter.modules.lock.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS
import com.thanksletter.modules.lock.exception.LockTypeException
import java.util.concurrent.TimeUnit.NANOSECONDS
import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.aspectj.lang.reflect.MethodSignature
import org.redisson.api.RLock
import org.redisson.api.RedissonClient
import org.springframework.context.expression.MethodBasedEvaluationContext
import org.springframework.core.DefaultParameterNameDiscoverer
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.expression.EvaluationContext
import org.springframework.expression.spel.standard.SpelExpressionParser
import org.springframework.stereotype.Component

@Aspect
@Component
@Order(value = Ordered.HIGHEST_PRECEDENCE)
class DistributedLockAspect(
    private val redissonClient: RedissonClient
) {

    companion object {
        private const val LOCK_KEY_PREFIX = "lock"
        private val EXPRESSION_PARSER = SpelExpressionParser()
        private val PARAMETER_NAME_DISCOVERER = DefaultParameterNameDiscoverer()
        private val HELD_LOCK_KEYS: ThreadLocal<List<String>> = ThreadLocal()
    }

    @Around(value = "@annotation(com.thanksletter.modules.lock.DistributedLock)")
    fun executeWithDistributedLock(joinPoint: ProceedingJoinPoint): Any? {
        val method = (joinPoint.signature as MethodSignature).method
        val distributedLock = method.getAnnotation(DistributedLock::class.java)
        val lockKeys = createLockKeys(
            joinPoint = joinPoint,
            distributedLock = distributedLock
        )
        val heldLockKeys = HELD_LOCK_KEYS.get().orEmpty()
        if (heldLockKeys.isEmpty()) {
            HELD_LOCK_KEYS.remove()
        } else {
            check(value = heldLockKeys.containsAll(lockKeys)) { "중복 요청 방지 범위가 올바르지 않습니다." }
            return joinPoint.proceed()
        }
        val locks = lockKeys.map { redissonClient.getLock(it) }
        acquire(
            locks = locks,
            distributedLock = distributedLock
        )
        HELD_LOCK_KEYS.set(lockKeys)
        try {
            return joinPoint.proceed()
        } finally {
            HELD_LOCK_KEYS.remove()
            locks.forEach { release(lock = it) }
        }
    }

    private fun createLockKeys(
        joinPoint: ProceedingJoinPoint,
        distributedLock: DistributedLock
    ): List<String> {
        val method = (joinPoint.signature as MethodSignature).method
        val context = MethodBasedEvaluationContext(
            joinPoint.target,
            method,
            joinPoint.args,
            PARAMETER_NAME_DISCOVERER
        )
        val lockKeys = distributedLock.keys
            .map {
                createLockKey(
                    name = distributedLock.name,
                    keyExpression = it,
                    context = context
                )
            }
            .distinct()
            .sorted()
        return lockKeys
    }

    private fun createLockKey(
        name: String,
        keyExpression: String,
        context: EvaluationContext
    ): String {
        val keyValue = EXPRESSION_PARSER.parseExpression(keyExpression).getValue(context)
        checkNotNull(value = keyValue) { "중복 요청 방지 키를 생성할 수 없습니다." }
        return "$LOCK_KEY_PREFIX:$name:$keyValue"
    }

    private fun acquire(
        locks: List<RLock>,
        distributedLock: DistributedLock
    ) {
        val waitNanos = distributedLock.timeUnit.toNanos(distributedLock.waitTime)
        val leaseNanos = distributedLock.timeUnit.toNanos(distributedLock.leaseTime)
        val acquireLeaseNanos = if (locks.size == 1) leaseNanos else waitNanos + leaseNanos
        val deadline = System.nanoTime() + waitNanos
        val acquiredLocks = mutableListOf<RLock>()
        locks.forEach {
            val acquired = tryLock(
                lock = it,
                waitNanos = maxOf(
                    a = 0L,
                    b = deadline - System.nanoTime()
                ),
                leaseNanos = acquireLeaseNanos,
                acquiredLocks = acquiredLocks
            )
            if (!acquired) {
                acquiredLocks.forEach { acquiredLock -> release(lock = acquiredLock) }
                throw LockTypeException.of(
                    codeAndMessage = REQUEST_IN_PROGRESS,
                    detailMessage = "같은 요청을 이미 처리하고 있습니다.",
                    cause = null
                )
            }
            acquiredLocks.add(element = it)
        }
        if (1 < locks.size) {
            resetLease(
                acquiredLocks = acquiredLocks,
                leaseNanos = leaseNanos
            )
        }
    }

    private fun tryLock(
        lock: RLock,
        waitNanos: Long,
        leaseNanos: Long,
        acquiredLocks: List<RLock>
    ): Boolean {
        try {
            val acquired = lock.tryLock(
                waitNanos,
                leaseNanos,
                NANOSECONDS
            )
            return acquired
        } catch (ex: InterruptedException) {
            acquiredLocks.forEach { release(lock = it) }
            Thread.currentThread().interrupt()
            throw LockTypeException.of(
                codeAndMessage = REQUEST_IN_PROGRESS,
                detailMessage = "같은 요청의 처리 대기가 중단되었습니다.",
                cause = ex
            )
        } catch (ex: RuntimeException) {
            throw releaseAfterFailure(
                acquiredLocks = acquiredLocks,
                exception = ex
            )
        }
    }

    private fun resetLease(
        acquiredLocks: List<RLock>,
        leaseNanos: Long
    ) {
        try {
            acquiredLocks.forEach {
                redissonClient.keys.expire(
                    it.name,
                    leaseNanos,
                    NANOSECONDS
                )
            }
        } catch (ex: RuntimeException) {
            throw releaseAfterFailure(
                acquiredLocks = acquiredLocks,
                exception = ex
            )
        }
    }

    private fun releaseAfterFailure(
        acquiredLocks: List<RLock>,
        exception: RuntimeException
    ): RuntimeException {
        val interrupted = Thread.currentThread().isInterrupted
        acquiredLocks.forEach { release(lock = it) }
        if (!interrupted) {
            return exception
        }
        val lockException = LockTypeException.of(
            codeAndMessage = REQUEST_IN_PROGRESS,
            detailMessage = "같은 요청의 처리 대기가 중단되었습니다.",
            cause = exception
        )
        return lockException
    }

    private fun release(lock: RLock) {
        val interrupted = Thread.interrupted()
        try {
            if (lock.isHeldByCurrentThread) {
                lock.unlock()
            }
        } catch (ex: RuntimeException) {
            log.warn(
                "중복 요청 방지 상태를 해제하지 못했습니다. 원인: {}",
                summarize(exception = ex)
            )
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt()
            }
        }
    }
}
