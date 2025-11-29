package com.dongmin.study.dongmin.service

import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Spring @Async vs Kotlin Coroutine 비교 테스트
 *
 * 이 테스트를 통해 두 방식의 차이점을 확인할 수 있습니다.
 */
@SpringBootTest
class AsyncVsCoroutineComparisonTest {

    @Autowired
    private lateinit var asyncService: SpringAsyncService

    @Autowired
    private lateinit var coroutineService: CoroutineService

    /**
     * 비교 포인트 1: 동시성 처리 성능
     *
     * 10개의 작업(각 1초)을 동시에 실행했을 때:
     * - 순차 실행: 약 10초
     * - 동시 실행: 약 1초 (이상적)
     */
    @Test
    @DisplayName("동시성 처리 성능 비교")
    fun `compare concurrent execution performance`() {
        val taskCount = 5
        val ids = (1L..taskCount).toList()

        // Spring @Async
        val asyncStart = System.currentTimeMillis()
        val asyncResults = asyncService.fetchMultipleData(ids)
        val asyncTime = System.currentTimeMillis() - asyncStart

        // Kotlin Coroutine
        val coroutineStart = System.currentTimeMillis()
        val coroutineResults = runBlocking {
            coroutineService.fetchMultipleData(ids)
        }
        val coroutineTime = System.currentTimeMillis() - coroutineStart

        println("""
            |
            |========================================
            |동시성 처리 성능 비교 (${taskCount}개 작업, 각 1초)
            |----------------------------------------
            |Spring @Async : ${asyncTime}ms
            |Kotlin Coroutine : ${coroutineTime}ms
            |----------------------------------------
            |* 순차 실행 시 예상 시간: ${taskCount * 1000}ms
            |* 두 방식 모두 동시 실행으로 ~1초 내외
            |========================================
        """.trimMargin())

        assertEquals(taskCount, asyncResults.size)
        assertEquals(taskCount, coroutineResults.size)

        // 동시 실행이므로 순차 실행(5초)보다 훨씬 빨라야 함
        assertTrue(asyncTime < 3000, "@Async should complete in ~1 second")
        assertTrue(coroutineTime < 3000, "Coroutine should complete in ~1 second")
    }

    /**
     * 비교 포인트 2: 코드 가독성 - 에러 처리
     */
    @Test
    @DisplayName("에러 처리 방식 비교")
    fun `compare error handling`() {
        // Spring @Async - CompletableFuture의 예외 처리
        val asyncException = try {
            asyncService.fetchDataWithError(1, shouldFail = true).get()
            null
        } catch (e: Exception) {
            e.cause // ExecutionException으로 감싸져서 옴
        }

        // Kotlin Coroutine - 일반적인 try-catch
        val coroutineException = runBlocking {
            try {
                coroutineService.fetchDataWithError(1, shouldFail = true)
                null
            } catch (e: Exception) {
                e // 직접 예외를 받음
            }
        }

        println("""
            |
            |========================================
            |에러 처리 방식 비교
            |----------------------------------------
            |@Async 예외 타입: ${asyncException?.javaClass?.simpleName}
            |  -> CompletableFuture는 ExecutionException으로 감싸서 전달
            |
            |Coroutine 예외 타입: ${coroutineException?.javaClass?.simpleName}
            |  -> 일반적인 try-catch로 직관적인 처리
            |========================================
        """.trimMargin())

        assertTrue(asyncException is RuntimeException)
        assertTrue(coroutineException is RuntimeException)
    }

    /**
     * 비교 포인트 3: 취소(Cancellation) 처리
     * 코루틴의 강력한 기능 중 하나!
     */
    @Test
    @DisplayName("취소 처리 비교 - 코루틴의 강점")
    fun `compare cancellation`() = runTest {
        val job = launch {
            try {
                coroutineService.fetchCancellableData(1)
            } catch (e: CancellationException) {
                println("작업이 취소되었습니다!")
            }
        }

        // 300ms 후 취소
        delay(300)
        job.cancel()
        job.join()

        println("""
            |
            |========================================
            |취소(Cancellation) 처리 비교
            |----------------------------------------
            |Kotlin Coroutine:
            |  - job.cancel()로 쉽게 취소 가능
            |  - CancellationException으로 취소 감지
            |  - 구조화된 동시성으로 자식 코루틴도 자동 취소
            |
            |Spring @Async:
            |  - Future.cancel(true)로 취소 가능
            |  - 하지만 실제 작업은 interrupt flag만 설정
            |  - Thread.sleep() 등에서만 중단됨
            |  - 세밀한 취소 제어 어려움
            |========================================
        """.trimMargin())

        assertTrue(job.isCancelled)
    }

    /**
     * 비교 포인트 4: 타임아웃 처리
     */
    @Test
    @DisplayName("타임아웃 처리 비교")
    fun `compare timeout handling`() = runTest {
        // Kotlin Coroutine - withTimeout
        val result = try {
            withTimeout(2000) {
                coroutineService.fetchData(1)
            }
        } catch (e: TimeoutCancellationException) {
            "타임아웃!"
        }

        println("""
            |
            |========================================
            |타임아웃 처리 비교
            |----------------------------------------
            |Kotlin Coroutine:
            |  withTimeout(ms) { ... } 으로 간단하게 처리
            |  TimeoutCancellationException 발생
            |
            |Spring @Async:
            |  future.get(timeout, TimeUnit) 사용
            |  TimeoutException 발생
            |  하지만 실제 작업은 계속 실행될 수 있음!
            |========================================
        """.trimMargin())

        assertTrue(result.contains("Result"))
    }

    /**
     * 비교 포인트 5: 스레드 사용량
     */
    @Test
    @DisplayName("스레드 사용 패턴 비교")
    fun `compare thread usage patterns`() {
        println("""
            |
            |========================================
            |스레드 사용 패턴 비교
            |----------------------------------------
            |Spring @Async:
            |  - ThreadPool 기반
            |  - 각 작업당 하나의 스레드 점유
            |  - Thread.sleep()으로 스레드 블로킹
            |  - 100개 동시 작업 = 100개 스레드 필요
            |
            |Kotlin Coroutine:
            |  - 경량 스레드 (코루틴)
            |  - delay()는 스레드를 블로킹하지 않음
            |  - 하나의 스레드에서 수천 개의 코루틴 실행 가능
            |  - 100,000개 코루틴도 몇 개의 스레드로 처리
            |========================================
        """.trimMargin())

        // 코루틴 10,000개 동시 실행 예시
        val startTime = System.currentTimeMillis()
        runBlocking {
            val jobs = (1..10_000).map {
                launch {
                    delay(100) // 스레드를 블로킹하지 않음!
                }
            }
            jobs.forEach { it.join() }
        }
        val elapsed = System.currentTimeMillis() - startTime

        println("10,000개 코루틴 실행 시간: ${elapsed}ms (스레드 수십 개로 처리)")
        assertTrue(elapsed < 5000, "10000 coroutines should complete quickly")
    }
}