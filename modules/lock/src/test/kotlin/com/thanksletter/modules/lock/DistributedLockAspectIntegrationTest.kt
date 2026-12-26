package com.thanksletter.modules.lock

import com.redis.testcontainers.RedisContainer
import com.thanksletter.modules.lock.common.ConcurrencyExecutor
import com.thanksletter.modules.lock.common.DistributedLockTestConfiguration
import com.thanksletter.modules.lock.common.DistributedLockTestService
import com.thanksletter.modules.lock.common.FakeTransactionManager
import com.thanksletter.modules.lock.common.LockFallbackRecorder
import com.thanksletter.modules.lock.exception.LockTypeException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.redisson.client.RedisException
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.testcontainers.utility.DockerImageName

@SpringJUnitConfig(classes = [DistributedLockTestConfiguration::class])
@DisplayName(value = "[IntegrationTest] 분산 락 통합 테스트")
internal class DistributedLockAspectIntegrationTest {

    companion object {
        private const val REDIS_IMAGE = "redis:7.2-bookworm"
        private const val FIRST_KEY = "1"
        private const val SECOND_KEY = "2"
        private const val THIRD_KEY = "3"
        private const val FIRST_LOCK_NAME = "lock:test:1"
        private const val SECOND_LOCK_NAME = "lock:test:2"
        private const val TASK_MILLIS = 300L
        private const val LATCH_TIMEOUT_SECONDS = 5L

        private val redisContainer: RedisContainer = RedisContainer(DockerImageName.parse(REDIS_IMAGE)).apply { start() }

        @JvmStatic
        @DynamicPropertySource
        fun registerProperties(registry: DynamicPropertyRegistry) {
            registry.add("redisson.address") { redisContainer.redisURI }
        }
    }

    @Autowired
    private lateinit var distributedLockTestService: DistributedLockTestService

    @Autowired
    private lateinit var lockFallbackRecorder: LockFallbackRecorder

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var transactionManager: FakeTransactionManager

    @BeforeEach
    fun setUp() {
        redissonClient.keys.flushall()
        lockFallbackRecorder.executedKeyValues.clear()
    }

    @Test
    @DisplayName(value = "같은 키를 다른 실행이 획득하고 있으면 LockTypeException이 발생한다.")
    fun sameKeyConcurrentExecutionTest() {
        val started = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val holder = Thread {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
                started.countDown()
                finished.await(
                    LATCH_TIMEOUT_SECONDS,
                    SECONDS
                )
            }
        }
        holder.start()
        started.await(
            LATCH_TIMEOUT_SECONDS,
            SECONDS
        )

        assertThrows<LockTypeException> {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) { }
        }

        finished.countDown()
        holder.join()
    }

    @Test
    @DisplayName(value = "대기 시간을 지정하면 같은 키의 동시 실행이 차례로 모두 성공한다.")
    fun sameKeyWaitExecutionTest() {
        val tasks = List(size = 3) {
            {
                distributedLockTestService.executeWithWait(key = FIRST_KEY) { Thread.sleep(TASK_MILLIS) }
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)

        assertTrue(results.all { it.isSuccess })
    }

    @Test
    @DisplayName(value = "다른 키는 동시에 실행해도 모두 성공한다.")
    fun differentKeyConcurrentExecutionTest() {
        val tasks = listOf(FIRST_KEY, SECOND_KEY).map {
            {
                distributedLockTestService.executeWithoutWait(key = it) { Thread.sleep(TASK_MILLIS) }
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)

        assertTrue(results.all { it.isSuccess })
    }

    @Test
    @DisplayName(value = "작업이 예외로 종료되어도 락을 해제한다.")
    fun failedTaskLockReleaseTest() {
        assertThrows<IllegalStateException> {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) { throw IllegalStateException("작업 실패") }
        }

        assertFalse(redissonClient.getLock(FIRST_LOCK_NAME).isLocked)
    }

    @Test
    @DisplayName(value = "만료 시간이 지나면 작업이 완료되지 않아도 다른 실행이 락을 획득한다.")
    fun expiredLockAcquisitionTest() {
        val started = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val holder = Thread {
            distributedLockTestService.executeWithShortLease(key = FIRST_KEY) {
                started.countDown()
                finished.await(
                    LATCH_TIMEOUT_SECONDS,
                    SECONDS
                )
            }
        }
        holder.start()
        started.await(
            LATCH_TIMEOUT_SECONDS,
            SECONDS
        )
        Thread.sleep(1_000)

        val result = runCatching { distributedLockTestService.executeWithoutWait(key = FIRST_KEY) { } }

        finished.countDown()
        holder.join()
        assertTrue(result.isSuccess)
    }

    @Test
    @DisplayName(value = "같은 스레드에서 같은 키로 다시 실행하면 대기 없이 성공한다.")
    fun reentrantExecutionTest() {
        val result = runCatching {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
                distributedLockTestService.executeWithoutWait(key = FIRST_KEY) { }
            }
        }

        assertAll(
            { assertTrue(result.isSuccess) },
            { assertFalse(redissonClient.getLock(FIRST_LOCK_NAME).isLocked) }
        )
    }

    @Test
    @DisplayName(value = "트랜잭션이 완료되는 시점에도 락을 획득하고 있다.")
    fun transactionCompletionLockHoldingTest() {
        var lockedAtCompletion = false

        distributedLockTestService.executeInTransaction(key = FIRST_KEY) {
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCompletion(status: Int) {
                        lockedAtCompletion = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
                    }
                }
            )
        }

        assertAll(
            { assertTrue(lockedAtCompletion) },
            { assertFalse(redissonClient.getLock(FIRST_LOCK_NAME).isLocked) }
        )
    }

    @Test
    @DisplayName(value = "락을 획득하지 못하면 트랜잭션을 시작하지 않는다.")
    fun lockFailureTransactionNotStartedTest() {
        val started = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val holder = Thread {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
                started.countDown()
                finished.await(
                    LATCH_TIMEOUT_SECONDS,
                    SECONDS
                )
            }
        }
        holder.start()
        started.await(
            LATCH_TIMEOUT_SECONDS,
            SECONDS
        )
        val startedCount = transactionManager.startedCount

        assertThrows<LockTypeException> {
            distributedLockTestService.executeInTransaction(key = FIRST_KEY) { }
        }

        finished.countDown()
        holder.join()
        assertEquals(startedCount, transactionManager.startedCount)
    }

    @Test
    @DisplayName(value = "메소드 인자로 락 키를 생성한다.")
    fun lockKeyGenerationTest() {
        var locked = false

        distributedLockTestService.executeWithoutWait(key = THIRD_KEY) {
            locked = redissonClient.getLock("lock:test:$THIRD_KEY").isLocked
        }

        assertTrue(locked)
    }

    @Test
    @DisplayName(value = "락을 획득한 실행 안에서 다른 키로 실행하면 두 락을 모두 획득한 채로 실행한다.")
    fun nestedDifferentKeyExecutionTest() {
        var firstLocked = false
        var secondLocked = false

        distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
            distributedLockTestService.executeWithoutWait(key = SECOND_KEY) {
                firstLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
                secondLocked = redissonClient.getLock(SECOND_LOCK_NAME).isLocked
            }
        }

        assertAll(
            { assertTrue(firstLocked) },
            { assertTrue(secondLocked) }
        )
    }

    @Test
    @DisplayName(value = "안쪽 실행이 완료되면 안쪽에서 획득한 락만 해제한다.")
    fun nestedInnerLockReleaseTest() {
        var firstLocked = false
        var secondLocked = true

        distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
            distributedLockTestService.executeWithoutWait(key = SECOND_KEY) { }
            firstLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
            secondLocked = redissonClient.getLock(SECOND_LOCK_NAME).isLocked
        }

        assertAll(
            { assertTrue(firstLocked) },
            { assertFalse(secondLocked) },
            { assertFalse(redissonClient.getLock(FIRST_LOCK_NAME).isLocked) }
        )
    }

    @Test
    @DisplayName(value = "안쪽 락을 다른 실행이 획득하고 있으면 LockTypeException이 발생하고 바깥 락도 해제한다.")
    fun nestedLockFailureReleaseTest() {
        val started = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val holder = Thread {
            distributedLockTestService.executeWithoutWait(key = SECOND_KEY) {
                started.countDown()
                finished.await(
                    LATCH_TIMEOUT_SECONDS,
                    SECONDS
                )
            }
        }
        holder.start()
        started.await(
            LATCH_TIMEOUT_SECONDS,
            SECONDS
        )

        assertThrows<LockTypeException> {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
                distributedLockTestService.executeWithoutWait(key = SECOND_KEY) { }
            }
        }
        val firstLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked

        finished.countDown()
        holder.join()
        assertFalse(firstLocked)
    }

    @Test
    @DisplayName(value = "안쪽 락을 기다리는 중 인터럽트되면 LockTypeException이 발생하고 인터럽트 상태를 유지한 채 바깥 락을 해제한다.")
    fun interruptedWaitExecutionTest() {
        val started = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val holder = Thread {
            distributedLockTestService.executeWithoutWait(key = SECOND_KEY) {
                started.countDown()
                finished.await(
                    LATCH_TIMEOUT_SECONDS,
                    SECONDS
                )
            }
        }
        holder.start()
        started.await(
            LATCH_TIMEOUT_SECONDS,
            SECONDS
        )
        val waitingThread = Thread.currentThread()
        val interrupter = Thread {
            Thread.sleep(TASK_MILLIS)
            waitingThread.interrupt()
        }
        interrupter.start()

        assertThrows<LockTypeException> {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
                distributedLockTestService.executeWithWait(key = SECOND_KEY) { }
            }
        }

        val interrupted = Thread.interrupted()
        val firstLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
        interrupter.join()
        finished.countDown()
        holder.join()
        assertAll(
            { assertTrue(interrupted) },
            { assertFalse(firstLocked) }
        )
    }

    @Test
    @DisplayName(value = "같은 키로 재진입한 실행의 만료 시간이 짧아도 바깥 실행의 락 만료 시간을 줄이지 않는다.")
    fun reentrantLeaseKeepingTest() {
        var lockedAfterInnerExecution = false

        distributedLockTestService.executeWithoutWait(key = FIRST_KEY) {
            distributedLockTestService.executeWithShortLease(key = FIRST_KEY) { Thread.sleep(1_000) }
            lockedAfterInnerExecution = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
        }

        assertTrue(lockedAfterInnerExecution)
    }

    @Test
    @DisplayName(value = "락을 확인하는 중 Redis 오류가 발생하면 지정한 대체 처리로 한 번만 실행한다.")
    fun redisFailureFallbackExecutionTest() {
        makeLockUnavailable()
        var executedCount = 0

        val result = distributedLockTestService.executeWithFallback(key = FIRST_KEY) {
            distributedLockTestService.executeWithFallback(key = FIRST_KEY) { ++executedCount }
        }

        assertAll(
            { assertEquals(1, result) },
            { assertEquals(1, executedCount) },
            { assertEquals(listOf(listOf(FIRST_KEY)), lockFallbackRecorder.executedKeyValues) }
        )
    }

    @Test
    @DisplayName(value = "대체 처리를 지정하지 않으면 Redis 오류가 그대로 발생한다.")
    fun redisFailureWithoutFallbackTest() {
        makeLockUnavailable()

        assertThrows<RedisException> {
            distributedLockTestService.executeWithoutWait(key = FIRST_KEY) { }
        }
    }

    @Test
    @DisplayName(value = "다른 실행이 락을 획득하고 있으면 대체 처리를 실행하지 않고 LockTypeException이 발생한다.")
    fun lockContentionWithoutFallbackTest() {
        val holder = Thread { redissonClient.getLock(FIRST_LOCK_NAME).lock() }
        holder.start()
        holder.join()

        assertThrows<LockTypeException> {
            distributedLockTestService.executeWithFallback(key = FIRST_KEY) { }
        }

        assertTrue(lockFallbackRecorder.executedKeyValues.isEmpty())
    }

    @Test
    @DisplayName(value = "작업에서 발생한 Redis 오류는 대체 처리를 실행하지 않고 그대로 발생한다.")
    fun taskRedisFailureTest() {
        assertThrows<RedisException> {
            distributedLockTestService.executeWithFallback(key = FIRST_KEY) { throw RedisException("작업 실패") }
        }

        assertTrue(lockFallbackRecorder.executedKeyValues.isEmpty())
    }

    private fun makeLockUnavailable() {
        redissonClient.getBucket<String>(FIRST_LOCK_NAME).set("unavailable")
    }
}
