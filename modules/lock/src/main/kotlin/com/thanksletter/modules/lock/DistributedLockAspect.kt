package com.thanksletter.modules.lock

import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.support.log.ExceptionSummary.summarize
import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.aspectj.lang.reflect.MethodSignature
import org.redisson.api.RLock
import org.redisson.api.RedissonClient
import org.redisson.client.RedisException
import org.springframework.beans.factory.BeanFactory
import org.springframework.core.DefaultParameterNameDiscoverer
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

@Aspect
@Component
@Order(value = Ordered.HIGHEST_PRECEDENCE)
class DistributedLockAspect(
    private val redissonClient: RedissonClient,
    private val beanFactory: BeanFactory
) {

    companion object {
        private val PARAMETER_NAME_DISCOVERER = DefaultParameterNameDiscoverer()
        private val HELD_LOCK_KEYS: ThreadLocal<MutableSet<String>> = ThreadLocal()
    }

    @Around(value = "@annotation(com.thanksletter.modules.lock.DistributedLock)")
    fun executeWithDistributedLock(joinPoint: ProceedingJoinPoint): Any? {
        val method = (joinPoint.signature as MethodSignature).method
        val distributedLock = method.getAnnotation(DistributedLock::class.java)
        val lockKey = LockKeyGenerator.generate(
            distributedLock = distributedLock,
            arguments = findArguments(joinPoint = joinPoint)
        )
        val heldLockKeys = HELD_LOCK_KEYS.get() ?: mutableSetOf<String>().also { HELD_LOCK_KEYS.set(it) }
        if (heldLockKeys.contains(element = lockKey)) {
            return joinPoint.proceed()
        }
        val lock = redissonClient.getLock(lockKey)
        var releaseRequired = true
        try {
            releaseRequired = acquireOrUseFallback(
                lock = lock,
                distributedLock = distributedLock
            )
            heldLockKeys.add(element = lockKey)
            if (releaseRequired) {
                return joinPoint.proceed()
            }
            return executeFallback(
                joinPoint = joinPoint,
                distributedLock = distributedLock
            )
        } finally {
            heldLockKeys.remove(element = lockKey)
            if (heldLockKeys.isEmpty()) {
                HELD_LOCK_KEYS.remove()
            }
            if (releaseRequired) {
                release(lock = lock)
            }
        }
    }

    private fun acquireOrUseFallback(
        lock: RLock,
        distributedLock: DistributedLock
    ): Boolean {
        try {
            acquire(
                lock = lock,
                distributedLock = distributedLock
            )
            return true
        } catch (ex: RedisException) {
            if (distributedLock.fallback == LockFallback::class) {
                throw ex
            }
            log.warn(
                "중복 요청 방지 상태를 확인하지 못했습니다. 원인: {}",
                summarize(exception = ex)
            )
            return false
        }
    }

    private fun executeFallback(
        joinPoint: ProceedingJoinPoint,
        distributedLock: DistributedLock
    ): Any? {
        val keyValues = LockKeyGenerator.findKeyValues(
            distributedLock = distributedLock,
            arguments = findArguments(joinPoint = joinPoint)
        )
        val lockFallback = beanFactory.getBean(distributedLock.fallback.java)
        return lockFallback.execute(keyValues = keyValues) { joinPoint.proceed() }
    }

    private fun findArguments(joinPoint: ProceedingJoinPoint): Map<String, Any?> {
        val method = (joinPoint.signature as MethodSignature).method
        val parameterNames = PARAMETER_NAME_DISCOVERER.getParameterNames(method).orEmpty()
        return parameterNames.zip(other = joinPoint.args).toMap()
    }

    private fun acquire(
        lock: RLock,
        distributedLock: DistributedLock
    ) {
        val acquired = tryLock(
            lock = lock,
            distributedLock = distributedLock
        )
        if (!acquired) {
            throw LockTypeException(
                message = "같은 요청을 이미 처리하고 있습니다.",
                cause = null
            )
        }
    }

    private fun tryLock(
        lock: RLock,
        distributedLock: DistributedLock
    ): Boolean {
        try {
            return lock.tryLock(
                distributedLock.waitTime,
                distributedLock.leaseTime,
                distributedLock.timeUnit
            )
        } catch (ex: InterruptedException) {
            Thread.currentThread().interrupt()
            throw LockTypeException(
                message = "같은 요청의 처리 대기가 중단되었습니다.",
                cause = ex
            )
        } catch (ex: RuntimeException) {
            if (!Thread.currentThread().isInterrupted) {
                throw ex
            }
            throw LockTypeException(
                message = "같은 요청의 처리 대기가 중단되었습니다.",
                cause = ex
            )
        }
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
