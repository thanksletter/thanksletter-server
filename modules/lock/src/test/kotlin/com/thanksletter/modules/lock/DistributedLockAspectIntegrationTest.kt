package com.thanksletter.modules.lock

import com.redis.testcontainers.RedisContainer
import com.thanksletter.modules.lock.common.ConcurrencyExecutor
import com.thanksletter.modules.lock.common.DistributedLockTestConfiguration
import com.thanksletter.modules.lock.common.DistributedLockTestService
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
        private const val OTHER_SECOND_LOCK_NAME = "lock:other:2"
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
    private lateinit var redissonClient: RedissonClient

    @BeforeEach
    fun setUp() {
        redissonClient.keys.flushall()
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
    @DisplayName(value = "여러 키 중 하나라도 다른 실행이 획득하고 있으면 LockTypeException이 발생하고 나머지 키도 획득하지 않는다.")
    fun overlappingKeysExecutionTest() {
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
            distributedLockTestService.executeWithKeysWithoutWait(
                firstKey = FIRST_KEY,
                secondKey = SECOND_KEY
            ) { }
        }

        val firstKeyLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
        finished.countDown()
        holder.join()
        assertFalse(firstKeyLocked)
    }

    @Test
    @DisplayName(value = "키 순서가 반대인 두 실행이 동시에 들어와도 교착 상태 없이 모두 성공한다.")
    fun reversedKeysConcurrentExecutionTest() {
        val tasks = listOf(
            {
                distributedLockTestService.executeWithKeysWithWait(
                    firstKey = FIRST_KEY,
                    secondKey = SECOND_KEY
                ) { Thread.sleep(TASK_MILLIS) }
            },
            {
                distributedLockTestService.executeWithKeysWithWait(
                    firstKey = SECOND_KEY,
                    secondKey = FIRST_KEY
                ) { Thread.sleep(TASK_MILLIS) }
            }
        )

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
    @DisplayName(value = "한 메소드에 붙인 이름이 다른 락을 모두 획득한 채로 실행한다.")
    fun namedLocksExecutionTest() {
        var firstLocked = false
        var otherLocked = false

        distributedLockTestService.executeWithNamedLocks(
            firstKey = FIRST_KEY,
            secondKey = SECOND_KEY
        ) {
            firstLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
            otherLocked = redissonClient.getLock(OTHER_SECOND_LOCK_NAME).isLocked
        }

        assertAll(
            { assertTrue(firstLocked) },
            { assertTrue(otherLocked) },
            { assertFalse(redissonClient.getLock(FIRST_LOCK_NAME).isLocked) },
            { assertFalse(redissonClient.getLock(OTHER_SECOND_LOCK_NAME).isLocked) }
        )
    }

    @Test
    @DisplayName(value = "키 값이 null이면 락을 획득하지 않고 실행한다.")
    fun nullKeyExecutionTest() {
        var lockCount = -1

        distributedLockTestService.executeWithNullableKey(key = null) {
            lockCount = redissonClient.keys.count().toInt()
        }

        assertEquals(0, lockCount)
    }

    @Test
    @DisplayName(value = "여러 키를 획득한 실행 안에서 그중 한 키로 다시 실행하면 성공한다.")
    fun nestedHeldKeyExecutionTest() {
        val result = runCatching {
            distributedLockTestService.executeWithKeysWithoutWait(
                firstKey = FIRST_KEY,
                secondKey = SECOND_KEY
            ) {
                distributedLockTestService.executeWithoutWait(key = SECOND_KEY) { }
            }
        }

        assertAll(
            { assertTrue(result.isSuccess) },
            { assertFalse(redissonClient.getLock(SECOND_LOCK_NAME).isLocked) }
        )
    }

    @Test
    @DisplayName(value = "한 실행의 키 값이 같으면 락 하나만 획득한다.")
    fun duplicateKeyExecutionTest() {
        var lockCount = 0L

        distributedLockTestService.executeWithKeysWithoutWait(
            firstKey = FIRST_KEY,
            secondKey = FIRST_KEY
        ) {
            lockCount = redissonClient.getLock(FIRST_LOCK_NAME).holdCount.toLong()
        }

        assertEquals(1L, lockCount)
    }

    @Test
    @DisplayName(value = "여러 키를 기다리는 중 인터럽트되면 LockTypeException이 발생하고 인터럽트 상태와 획득한 락 해제를 유지한다.")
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
            distributedLockTestService.executeWithKeysWithWait(
                firstKey = FIRST_KEY,
                secondKey = SECOND_KEY
            ) { }
        }

        val interrupted = Thread.interrupted()
        val firstKeyLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
        interrupter.join()
        finished.countDown()
        holder.join()
        assertAll(
            { assertTrue(interrupted) },
            { assertFalse(firstKeyLocked) }
        )
    }

    @Test
    @DisplayName(value = "여러 키 중 뒤쪽 키를 기다리는 동안 앞서 획득한 락의 만료 시간이 지나도 모든 락을 획득한 채로 실행한다.")
    fun waitedKeysLeaseTest() {
        val started = CountDownLatch(1)
        val holder = Thread {
            distributedLockTestService.executeWithoutWait(key = SECOND_KEY) {
                started.countDown()
                Thread.sleep(1_000)
            }
        }
        holder.start()
        started.await(
            LATCH_TIMEOUT_SECONDS,
            SECONDS
        )
        var firstKeyLocked = false

        distributedLockTestService.executeWithKeysWithWaitAndShortLease(
            firstKey = FIRST_KEY,
            secondKey = SECOND_KEY
        ) {
            firstKeyLocked = redissonClient.getLock(FIRST_LOCK_NAME).isLocked
        }

        holder.join()
        assertTrue(firstKeyLocked)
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
}
