package com.thanksletter.modules.lock

import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.support.log.ExceptionSummary.summarize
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
        private val HELD_LOCK_KEYS: ThreadLocal<MutableSet<String>> = ThreadLocal()
    }

    @Around(value = "@annotation(com.thanksletter.modules.lock.DistributedLock) || @annotation(com.thanksletter.modules.lock.DistributedLocks)")
    fun executeWithDistributedLock(joinPoint: ProceedingJoinPoint): Any? {
        val method = (joinPoint.signature as MethodSignature).method
        val distributedLocks = method.getAnnotationsByType(DistributedLock::class.java)
        val heldLockKeys = HELD_LOCK_KEYS.get() ?: mutableSetOf<String>().also { HELD_LOCK_KEYS.set(it) }
        val acquiredLockKeys = mutableListOf<String>()
        val acquiredLocks = mutableListOf<RLock>()
        try {
            distributedLocks.forEach {
                val lockKeys = createLockKeys(
                    joinPoint = joinPoint,
                    distributedLock = it
                ).filterNot { lockKey -> heldLockKeys.contains(lockKey) }
                if (lockKeys.isEmpty()) {
                    return@forEach
                }
                val locks = lockKeys.map { lockKey -> redissonClient.getLock(lockKey) }
                acquire(
                    locks = locks,
                    distributedLock = it
                )
                acquiredLockKeys.addAll(elements = lockKeys)
                acquiredLocks.addAll(elements = locks)
                heldLockKeys.addAll(elements = lockKeys)
            }
            return joinPoint.proceed()
        } finally {
            heldLockKeys.removeAll(elements = acquiredLockKeys.toSet())
            if (heldLockKeys.isEmpty()) {
                HELD_LOCK_KEYS.remove()
            }
            acquiredLocks.asReversed().forEach { release(lock = it) }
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
        return distributedLock.keys
            .mapNotNull {
                createLockKey(
                    name = distributedLock.name,
                    keyExpression = it,
                    context = context
                )
            }
            .distinct()
            .sorted()
    }

    private fun createLockKey(
        name: String,
        keyExpression: String,
        context: EvaluationContext
    ): String? {
        val keyValue = EXPRESSION_PARSER.parseExpression(keyExpression).getValue(context) ?: return null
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
                throw LockTypeException(
                    message = "같은 요청을 이미 처리하고 있습니다.",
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
            return lock.tryLock(
                waitNanos,
                leaseNanos,
                NANOSECONDS
            )
        } catch (ex: InterruptedException) {
            acquiredLocks.forEach { release(lock = it) }
            Thread.currentThread().interrupt()
            throw LockTypeException(
                message = "같은 요청의 처리 대기가 중단되었습니다.",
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
        return LockTypeException(
            message = "같은 요청의 처리 대기가 중단되었습니다.",
            cause = exception
        )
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
