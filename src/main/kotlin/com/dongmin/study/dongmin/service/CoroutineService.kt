package com.dongmin.study.dongmin.service

import kotlinx.coroutines.*
import kotlinx.coroutines.slf4j.MDCContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * Kotlin Coroutine을 사용한 비동기 처리 서비스
 *
 * 특징:
 * - 경량 스레드(코루틴) 기반의 비동기 처리
 * - suspend 함수를 통한 직관적인 비동기 코드
 * - 구조화된 동시성(Structured Concurrency) 지원
 * - 스레드를 블로킹하지 않고 일시 중단(suspend)
 */
@Service
class CoroutineService {

    private val log = LoggerFactory.getLogger(javaClass)

    // 코루틴 실행을 위한 디스패처 설정
    private val ioDispatcher = Dispatchers.IO

    /**
     * 단일 비동기 작업 실행 (suspend 함수)
     */
    suspend fun fetchData(id: Long): String {
        val threadName = Thread.currentThread().name
        log.info("[Coroutine] 작업 시작 - id: $id, thread: $threadName")

        // I/O 작업 시뮬레이션 - delay는 스레드를 블로킹하지 않음!
        delay(1000)

        log.info("[Coroutine] 작업 완료 - id: $id, thread: ${Thread.currentThread().name}")
        return "Coroutine Result for $id"
    }

    /**
     * 여러 비동기 작업을 동시에 실행 (async/await 패턴)
     */
    suspend fun fetchMultipleData(ids: List<Long>): List<String> = coroutineScope {
        val startTime = System.currentTimeMillis()
        log.info("[Coroutine] 다중 작업 시작 - 총 ${ids.size}개")

        // 모든 작업을 동시에 시작 (async)
        val deferreds = ids.map { id ->
            async(ioDispatcher) {
                fetchData(id)
            }
        }

        // 모든 결과 대기 (awaitAll)
        val results = deferreds.awaitAll()

        val elapsed = System.currentTimeMillis() - startTime
        log.info("[Coroutine] 다중 작업 완료 - 소요시간: ${elapsed}ms")

        results
    }

    /**
     * 에러 처리가 포함된 비동기 작업
     * - supervisorScope: 하나의 자식이 실패해도 다른 자식에 영향 없음
     */
    suspend fun fetchDataWithError(id: Long, shouldFail: Boolean): String {
        val threadName = Thread.currentThread().name
        log.info("[Coroutine] 에러 테스트 작업 시작 - id: $id, thread: $threadName")

        delay(500)

        if (shouldFail) {
            throw RuntimeException("Coroutine 작업 실패 - id: $id")
        }

        return "Success for $id"
    }

    /**
     * 타임아웃이 포함된 작업
     */
    suspend fun fetchDataWithTimeout(id: Long, timeoutMs: Long): String {
        return withTimeout(timeoutMs) {
            log.info("[Coroutine] 타임아웃 작업 시작 - id: $id, timeout: ${timeoutMs}ms")
            delay(500) // 작업 시뮬레이션
            "Result with timeout for $id"
        }
    }

    /**
     * 취소 가능한 작업 (Cancellation)
     */
    suspend fun fetchCancellableData(id: Long): String {
        log.info("[Coroutine] 취소 가능 작업 시작 - id: $id")

        repeat(10) { i ->
            // 취소 지점 - 코루틴이 취소되면 여기서 CancellationException 발생
            yield()
            log.info("[Coroutine] 작업 진행 중... $i/10")
            delay(100)
        }

        return "Cancellable result for $id"
    }

    /**
     * 블로킹 코드를 위한 래퍼 (runBlocking은 컨트롤러에서 사용)
     */
    fun fetchDataBlocking(id: Long): String = runBlocking {
        fetchData(id)
    }
}